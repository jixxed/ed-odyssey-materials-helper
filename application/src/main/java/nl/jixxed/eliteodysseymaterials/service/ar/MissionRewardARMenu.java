/*
 * Copyright (c) 2026 Jixxed
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */


package nl.jixxed.eliteodysseymaterials.service.ar;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import me.xdrop.fuzzywuzzy.FuzzySearch;
import me.xdrop.fuzzywuzzy.model.BoundExtractedResult;
import nl.edomh.core.ResourceProvider;
import nl.edomh.core.constants.PreferenceConstants;
import nl.edomh.core.enums.ApplicationLocale;
import nl.edomh.core.enums.Asset;
import nl.edomh.core.enums.Data;
import nl.edomh.core.enums.Encoded;
import nl.edomh.core.enums.Good;
import nl.edomh.core.enums.Manufactured;
import nl.edomh.core.enums.Material;
import nl.edomh.core.enums.Raw;
import nl.edomh.core.service.LocaleService;
import nl.edomh.core.service.PreferencesService;
import nl.jixxed.eliteodysseymaterials.service.OCRService;
import nl.jixxed.tess4j.TesseractException;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Marks missions on the mission board that reward a material on a wishlist.
 * Rewards are located by the material icon in front of them, so it works for any scroll position.
 */
@Slf4j
public class MissionRewardARMenu implements ARMenu {
    private static final double MATCHING_THRESHOLD = 0.75;
    //the template was taken from a 2560x1440 screen, which is scale 1 for MissionRewardMenu
    private static final String ICON_TEMPLATE = "images/opencv/cv_template_material_reward.png";
    private static final int OCR_UPSCALE = 3;
    private static final double MAX_TEXT_DIFFERENCE = 0.1;
    //on foot missions reward Odyssey materials, ship missions reward Horizons materials
    private static final List<Material> MATERIALS = Stream.<Material[]>of(
                    Data.values(), Good.values(), Asset.values(),
                    Raw.values(), Encoded.values(), Manufactured.values())
            .flatMap(Arrays::stream)
            .filter(material -> !material.isUnknown())
            .toList();

    private final ScreenshotService screenshotService = GDIScreenshotService.getInstance();
    private final MissionRewardMenu menu = new MissionRewardMenu(2560, 1440);
    private final Mat iconTemplate = loadIconTemplate();
    @Getter
    private final AtomicBoolean visible = new AtomicBoolean(false);
    private int contentX;
    private int contentY;
    private Mat capture;
    private List<Integer> icons = List.of();
    private List<Integer> previousIcons = List.of();
    private List<Mat> previousTexts = List.of();
    private boolean rendered = false;

    static Mat loadIconTemplate() {
        try (final InputStream stream = ResourceProvider.getResourceAsStream(ICON_TEMPLATE)) {
            return toGray(ImageIO.read(stream));
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Mat toGray(final BufferedImage image) {
        final int width = image.getWidth();
        final int height = image.getHeight();
        final int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
        final byte[] gray = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            final int rgb = pixels[i];
            gray[i] = (byte) ((299 * ((rgb >> 16) & 0xFF) + 587 * ((rgb >> 8) & 0xFF) + 114 * (rgb & 0xFF)) / 1000);
        }
        final Mat mat = new Mat(height, width, CvType.CV_8UC1);
        mat.put(0, 0, gray);
        return mat;
    }

    /**
     * Finds the vertical centers of all fully visible material icons, from top to bottom.
     */
    static List<Integer> findIcons(final Mat capture, final Mat iconTemplate, final MissionRewardMenu menu) {
        final List<Integer> icons = new ArrayList<>();
        final Mat template = new Mat();
        final Mat result = new Mat();
        final Mat column = capture.submat(0, capture.rows(), 0, Math.min(capture.cols(), menu.getIconColumnWidth()));
        try {
            Imgproc.resize(iconTemplate, template, new Size(), menu.getScale(), menu.getScale(),
                    menu.getScale() < 1 ? Imgproc.INTER_AREA : Imgproc.INTER_CUBIC);
            if (column.cols() < template.cols() || column.rows() < template.rows()) {
                return icons;
            }
            Imgproc.matchTemplate(column, template, result, Imgproc.TM_CCOEFF_NORMED);
            //a highlighted mission has dark text on a light background, which results in a negative match
            Core.absdiff(result, Scalar.all(0), result);
            final int margin = (int) (menu.getRowHeight() / 2);
            Core.MinMaxLocResult best = Core.minMaxLoc(result);
            while (best.maxVal > MATCHING_THRESHOLD) {
                final int y = (int) best.maxLoc.y;
                icons.add(y + template.rows() / 2);
                result.rowRange(Math.max(0, y - margin), Math.min(result.rows(), y + margin + 1)).setTo(Scalar.all(0));
                best = Core.minMaxLoc(result);
            }
        } finally {
            template.release();
            result.release();
            column.release();
        }
        icons.sort(null);
        return icons;
    }

    /**
     * Cuts out the reward text as black text on a white background.
     */
    static Mat extractText(final Mat capture, final int iconY, final MissionRewardMenu menu) {
        final Rectangle area = menu.getRewardText(iconY);
        final int x = (int) area.getX();
        final int y = Math.max(0, (int) area.getY());
        final Mat text = capture.submat(new Rect(x, y,
                Math.min(capture.cols() - x, (int) area.getWidth()),
                Math.min(capture.rows() - y, (int) area.getHeight())));
        final Mat binary = new Mat();
        Imgproc.resize(text, binary, new Size(), OCR_UPSCALE, OCR_UPSCALE, Imgproc.INTER_CUBIC);
        Imgproc.threshold(binary, binary, 0, 255, Imgproc.THRESH_BINARY + Imgproc.THRESH_OTSU);
        text.release();
        //text covers less than half of the area
        if (Core.countNonZero(binary) < binary.total() / 2) {
            Core.bitwise_not(binary, binary);
        }
        return binary;
    }

    /**
     * Removes the amount, "SUIT SCHEMATIC: 3" becomes "SUIT SCHEMATIC".
     */
    static String cleanName(final String ocr) {
        return ocr.replaceAll("\\s+", " ")
                .replaceAll("[:：].*$", "")
                .replaceAll("[\\s\\d]+$", "")
                .trim();
    }

    private static String getCharacters(final Locale locale) {
        return MATERIALS.stream()
                .map(material -> LocaleService.getLocalizedStringForLocale(locale, material.getLocalizationKey()))
                .map(name -> name + name.toUpperCase(locale))
                .flatMapToInt(String::codePoints)
                .distinct()
                .mapToObj(Character::toString)
                .collect(Collectors.joining()) + "0123456789:";
    }

    static Material readMaterial(final Mat text) throws TesseractException {
        final Locale locale = ApplicationLocale.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_LOCALE, "ENGLISH")).getLocale();
        OCRService.setCharWhitelist(getCharacters(locale));
        final String name = cleanName(OCRService.imageToString(CvHelper.mat2Img(text)));
        final Material material = findMaterial(name, locale);
        log.debug("mission reward '{}' detected as {}", name, material);
        return material;
    }

    static Material findMaterial(final String name, final Locale locale) {
        if (name.isBlank()) {
            return null;
        }
        if (PreferencesService.getPreference(PreferenceConstants.AR_SEARCH_METHOD, "EXACT").equals("FUZZY")) {
            final BoundExtractedResult<Material> match = FuzzySearch.extractOne(removeSpaces(name), MATERIALS, material -> getName(material, locale));
            return match.getScore() < PreferencesService.getPreference(PreferenceConstants.AR_FUZZY_SCORE, 90) ? null : match.getReferent();
        }
        return MATERIALS.stream()
                .filter(material -> getName(material, locale).equalsIgnoreCase(removeSpaces(name)))
                .findFirst()
                .orElse(null);
    }

    private static String getName(final Material material, final Locale locale) {
        return removeSpaces(LocaleService.getLocalizedStringForLocale(locale, material.getLocalizationKey()));
    }

    private static String removeSpaces(final String text) {
        return text.replaceAll("\\s", "");
    }

    static boolean isSameText(final Mat first, final Mat second) {
        if (!first.size().equals(second.size())) {
            return false;
        }
        final Mat difference = new Mat();
        Core.absdiff(first, second, difference);
        final int changed = Core.countNonZero(difference);
        difference.release();
        final long ink = Math.max(first.total() - Core.countNonZero(first), second.total() - Core.countNonZero(second));
        return changed <= ink * MAX_TEXT_DIFFERENCE;
    }

    private static boolean isSameText(final List<Mat> first, final List<Mat> second) {
        if (first.size() != second.size()) {
            return false;
        }
        for (int i = 0; i < first.size(); i++) {
            if (!isSameText(first.get(i), second.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void update(final int x, final int y, final int w, final int h) {
        contentX = x;
        contentY = y;
        if (w != menu.getContentWidth() || h != menu.getContentHeight()) {
            menu.update(w, h);
            reset();
        }
    }

    @Override
    public boolean isMenuVisible(final WindowInfo targetWindowInfo) {
        if (targetWindowInfo.hwnd == 0 || User32.INSTANCE.GetForegroundWindow() != targetWindowInfo.hwnd) {
            return false;
        }
        final java.awt.Rectangle bounds = menu.getCapture().getAwtRectangle().getBounds();
        if (bounds.isEmpty()) {
            return false;
        }
        if (capture != null) {
            capture.release();
        }
        capture = toGray(screenshotService.getScreenshot(new java.awt.Point(contentX, contentY), bounds, null));
        icons = findIcons(capture, iconTemplate, menu);
        return !icons.isEmpty();
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void analyzeAndRender(final WindowInfo targetWindowInfo, final Consumer<Image> resultConsumer) {
        if (!visible.get() || capture == null) {
            return;
        }
        final List<Mat> texts = icons.stream().map(iconY -> extractText(capture, iconY, menu)).toList();
        final boolean unchanged = icons.equals(previousIcons) && isSameText(texts, previousTexts);
        previousTexts.forEach(Mat::release);
        previousTexts = texts;
        previousIcons = icons;
        if (!unchanged) {
            //wait until scrolling has stopped before reading the text
            rendered = false;
            resultConsumer.accept(null);
        } else if (!rendered) {
            final List<MissionReward> rewards = new ArrayList<>();
            try {
                for (int i = 0; i < icons.size(); i++) {
                    rewards.add(new MissionReward(icons.get(i), readMaterial(texts.get(i))));
                }
            } catch (final TesseractException e) {
                log.error("Failed to read mission rewards", e);
            }
            resultConsumer.accept(SwingFXUtils.toFXImage(MenuOverlayRenderer.renderMenu(menu, rewards), null));
            rendered = true;
        }
    }

    @Override
    public void clear() {
        visible.set(false);
        reset();
    }

    private void reset() {
        previousTexts.forEach(Mat::release);
        previousTexts = List.of();
        previousIcons = List.of();
        rendered = false;
    }
}
