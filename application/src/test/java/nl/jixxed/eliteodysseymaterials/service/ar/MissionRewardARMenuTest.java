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

import nl.edomh.core.enums.Asset;
import nl.edomh.core.enums.Data;
import nl.edomh.core.enums.Encoded;
import nl.edomh.core.enums.Good;
import nl.edomh.core.enums.Manufactured;
import nl.edomh.core.enums.Material;
import nl.edomh.core.enums.Raw;
import nu.pattern.OpenCV;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.opencv.core.Core;
import org.opencv.core.Mat;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Tag("manual")
class MissionRewardARMenuTest {
    private static final List<Material> EXPECTED = List.of(
            Data.EXTRACTIONYIELDDATA, Good.SUITSCHEMATIC, Data.CHEMICALPATENTS, Asset.OPTICALLENS, Asset.VISCOELASTICPOLYMER, Asset.OPTICALFIBRE);

    @BeforeAll
    static void loadOpenCV() {
        OpenCV.loadLocally();
    }

    @ParameterizedTest
    @CsvSource({"2560,1440", "1920,1080", "3840,2160", "3440,1440", "3840,1600", "1920,1200"})
    void readsRewards(final int width, final int height) throws Exception {
        final MissionRewardMenu menu = new MissionRewardMenu(width, height);
        final Mat capture = capture("/ar/mission_board_english2560x1440.png", menu);

        Assertions.assertThat(read(capture, menu)).isEqualTo(EXPECTED);
    }

    @ParameterizedTest
    @CsvSource({"2560,1440", "1920,1080", "3840,2160", "3440,1440", "3840,1600", "1920,1200"})
    void readsShipMissionRewards(final int width, final int height) throws Exception {
        //most missions on this board have no material reward, the one at the top is partially scrolled out of view
        final MissionRewardMenu menu = new MissionRewardMenu(width, height);
        final Mat capture = capture("/ar/mission_board_ship_english2560x1440.png", menu);

        Assertions.assertThat(read(capture, menu)).isEqualTo(List.of(Manufactured.PROTOHEATRADIATORS));
    }

    @Test
    void findsOnFootAndShipMaterials() {
        Assertions.assertThat(MissionRewardARMenu.findMaterial("EXCEPTIONAL SCRAMBLED EMISSION DATA", Locale.ENGLISH)).isEqualTo(Encoded.SCRAMBLEDEMISSIONDATA);
        Assertions.assertThat(MissionRewardARMenu.findMaterial("PROTOHEAT RADIATORS", Locale.ENGLISH)).isEqualTo(Manufactured.PROTOHEATRADIATORS);
        Assertions.assertThat(MissionRewardARMenu.findMaterial("CARBON", Locale.ENGLISH)).isEqualTo(Raw.CARBON);
        Assertions.assertThat(MissionRewardARMenu.findMaterial("SUIT SCHEMATIC", Locale.ENGLISH)).isEqualTo(Good.SUITSCHEMATIC);
        Assertions.assertThat(MissionRewardARMenu.findMaterial("REPUTATION", Locale.ENGLISH)).isNull();
    }

    @Test
    void readsHighlightedRewards() throws Exception {
        //a highlighted mission has dark text on a light background
        final MissionRewardMenu menu = new MissionRewardMenu(2560, 1440);
        final Mat capture = capture("/ar/mission_board_english2560x1440.png", menu);
        Core.bitwise_not(capture, capture);

        Assertions.assertThat(read(capture, menu)).isEqualTo(EXPECTED);
    }

    @ParameterizedTest
    @CsvSource({"/ar/2560x1440.png", "/ar/2560x1440_false.png", "/ar/3840x1600.png", "/ar/dataport_english_yellow2560x1440.png", "/ar/dataport_german_red.png", "/ar/dataport_russian_orange.png"})
    void ignoresOtherScreens(final String image) throws Exception {
        final BufferedImage screen = load(image);
        final MissionRewardMenu menu = new MissionRewardMenu(screen.getWidth(), screen.getHeight());

        Assertions.assertThat(MissionRewardARMenu.findIcons(capture(image, menu), MissionRewardARMenu.loadIconTemplate(), menu)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"SUIT SCHEMATIC: 3,SUIT SCHEMATIC", "OPTICAL LENS 15,OPTICAL LENS", "OPTICAL FIBRE : 13,OPTICAL FIBRE"})
    void removesAmount(final String ocr, final String expected) {
        Assertions.assertThat(MissionRewardARMenu.cleanName(ocr + "\n")).isEqualTo(expected);
    }

    private static List<Material> read(final Mat capture, final MissionRewardMenu menu) throws Exception {
        final List<Material> materials = new ArrayList<>();
        for (final int iconY : MissionRewardARMenu.findIcons(capture, MissionRewardARMenu.loadIconTemplate(), menu)) {
            materials.add(MissionRewardARMenu.readMaterial(MissionRewardARMenu.extractText(capture, iconY, menu)));
        }
        return materials;
    }

    private static BufferedImage load(final String image) throws IOException {
        try (InputStream stream = MissionRewardARMenuTest.class.getResourceAsStream(image)) {
            return ImageIO.read(stream);
        }
    }

    /**
     * Scales the image to fit the center of the screen and cuts out the captured area.
     */
    private static Mat capture(final String image, final MissionRewardMenu menu) throws IOException {
        final BufferedImage source = load(image);
        final BufferedImage screen = new BufferedImage(menu.getContentWidth(), menu.getContentHeight(), BufferedImage.TYPE_INT_RGB);
        final double scale = Math.min((double) screen.getWidth() / source.getWidth(), (double) screen.getHeight() / source.getHeight());
        final int width = (int) Math.round(source.getWidth() * scale);
        final int height = (int) Math.round(source.getHeight() * scale);
        final Graphics2D graphics = screen.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(source, (screen.getWidth() - width) / 2, (screen.getHeight() - height) / 2, width, height, null);
        graphics.dispose();
        final java.awt.Rectangle bounds = menu.getCapture().getAwtRectangle().getBounds();
        return MissionRewardARMenu.toGray(screen.getSubimage(bounds.x, bounds.y, bounds.width, bounds.height));
    }
}
