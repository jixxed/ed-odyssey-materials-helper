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

import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.constants.OdysseyBlueprintConstants;
import nl.edomh.core.constants.PreferenceConstants;
import nl.edomh.core.domain.IntegerRange;
import nl.edomh.core.domain.Storage;
import nl.edomh.core.enums.Asset;
import nl.edomh.core.enums.Data;
import nl.edomh.core.enums.HorizonsMaterial;
import nl.edomh.core.enums.Material;
import nl.edomh.core.enums.OdysseyMaterial;
import nl.edomh.core.service.LocaleService;
import nl.edomh.core.service.PreferencesService;
import nl.edomh.core.service.StorageService;
import nl.edomh.core.service.WishlistService;
import org.jspecify.annotations.NonNull;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Locale;

@Slf4j
public class MenuOverlayRenderer {

    public static BufferedImage renderMenu(final DataportDownloadMenu dataportDownloadMenu) {
//        final int contentWidth = downloadMenu.getContentWidth();
//        final int contentHeight = downloadMenu.getContentHeight();
        final BufferedImage bufferedImage = new BufferedImage((int) dataportDownloadMenu.getMenu().getWidth(), (int) dataportDownloadMenu.getMenu().getHeight(), BufferedImage.TYPE_4BYTE_ABGR);
        Graphics2D graphics = bufferedImage.createGraphics();
//        final AtomicBoolean isFullyRendered = new AtomicBoolean(true);

//        graphics.setColor(Color.WHITE);
//        graphics.drawRect((int) downloadMenu.getTerminalType().getX(), (int) downloadMenu.getTerminalType().getY(), (int) downloadMenu.getTerminalType().getWidth(), (int) downloadMenu.getTerminalType().getHeight());

        for (int index = 1; index <= dataportDownloadMenu.getMenuSize(); index++) {
            final OdysseyMaterial odysseyMaterial = dataportDownloadMenu.getDownloadData().get(index);
//            if (downloadMenu.isMenuItemVisible(index) && !downloadMenu.isScanned(index)) {
//                log.debug("not scanned index:" + index);
//                isFullyRendered.set(false);
//            }
//            graphics.setColor(Color.YELLOW);
//            graphics.drawRect((int) (downloadMenu.getMenuItemX(index) + downloadMenu.getMenuTextReadOffset().getX()), (int) (downloadMenu.getMenuItemY(index) + downloadMenu.getMenuTextReadOffset().getY()), (int) downloadMenu.getMenuTextReadOffset().getWidth(), (int) downloadMenu.getMenuTextReadOffset().getHeight());
            if (dataportDownloadMenu.isMenuItemVisible(index) && Data.UNKNOWN != odysseyMaterial && odysseyMaterial != null) {
                graphics.setColor(Color.WHITE);
                if (Locale.forLanguageTag("ru").equals(LocaleService.getCurrentLocale())) {
                    graphics.setFont(new Font("Eurostile-Roman", Font.BOLD, (int) (dataportDownloadMenu.getFontSize())));
                } else {
//                    graphics.setFont(new Font("Eurostile-Roman", Font.BOLD, (int) (downloadMenu.getFontSize())));
                    graphics.setFont(new Font("Euro Caps", Font.BOLD, (int) (dataportDownloadMenu.getFontSize())));
                }
                graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                final double menuItemY = dataportDownloadMenu.getMenuItemY(index) + dataportDownloadMenu.getMenuItemPositionYOffset();

                final int x = (int) (dataportDownloadMenu.getMenuItemX(index) + dataportDownloadMenu.getMenuTextWriteOffsetX());
                double offset = dataportDownloadMenu.getMenuItem(index).getY() < dataportDownloadMenu.getVisibleViewPortRect().getY() ? dataportDownloadMenu.getMenuItemDefaultHeight() - dataportDownloadMenu.getMenuItemVisibleHeight(index) : 0;
                final int y = (int) (menuItemY + dataportDownloadMenu.getMenuTextWriteOffsetY() + offset);
                final Color color;
                if (WishlistService.isMaterialOnWishlist(odysseyMaterial)) {
                    final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_WISHLIST_COLOR, javafx.scene.paint.Color.LIME.toString()));
                    color = new Color((float) preference.getRed(),
                            (float) preference.getGreen(),
                            (float) preference.getBlue(),
                            (float) preference.getOpacity());
                } else if (OdysseyBlueprintConstants.isEngineeringOrBlueprintIngredientWithOverride(odysseyMaterial)) {
                    final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_BLUEPRINT_COLOR, javafx.scene.paint.Color.BLUE.toString()));
                    color = new Color((float) preference.getRed(),
                            (float) preference.getGreen(),
                            (float) preference.getBlue(),
                            (float) preference.getOpacity());
                } else if (odysseyMaterial.isPowerplay()) {
                    final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_POWERPLAY_COLOR, javafx.scene.paint.Color.PURPLE.toString()));
                    color = new Color((float) preference.getRed(),
                            (float) preference.getGreen(),
                            (float) preference.getBlue(),
                            (float) preference.getOpacity());
                } else {
                    final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_IRRELEVANT_COLOR, javafx.scene.paint.Color.RED.toString()));
                    color = new Color((float) preference.getRed(),
                            (float) preference.getGreen(),
                            (float) preference.getBlue(),
                            (float) preference.getOpacity());
                }
                if (dataportDownloadMenu.isMenuItemLabelVisible(index)) {
                    final String text;
                    final Integer backPackValue = StorageService.getMaterialStorage(odysseyMaterial).getBackPackValue();
                    final String backPackText = backPackValue > 0 ? "(" + backPackValue + ")" : "";
                    if (WishlistService.isMaterialOnWishlist(odysseyMaterial)) {
                        text = LocaleService.getLocalizedStringForCurrentLocale("ar.overlay.wishlist") + " - " + StorageService.getMaterialStorage(odysseyMaterial).getTotalValue() + backPackText + "/" + WishlistService.getAllWishlistsCount(odysseyMaterial);
                    } else if (OdysseyBlueprintConstants.isEngineeringOrBlueprintIngredientWithOverride(odysseyMaterial)) {
                        text = LocaleService.getLocalizedStringForCurrentLocale("ar.overlay.blueprint") + " - " + StorageService.getMaterialStorage(odysseyMaterial).getTotalValue() + backPackText;
                    } else if (odysseyMaterial.isPowerplay()) {
                        text = LocaleService.getLocalizedStringForCurrentLocale("ar.overlay.powerplay");
                    } else {
                        text = LocaleService.getLocalizedStringForCurrentLocale("ar.overlay.irrelevant");
                    }
                    final FontMetrics fm = graphics.getFontMetrics();
                    final Rectangle2D rect = fm.getStringBounds(text, graphics);
                    graphics.setColor(Color.BLACK);
                    graphics.fillRect(x - fm.getAscent(),
                            y,
                            (int) rect.getWidth() + fm.getAscent() * 2,
                            (int) fm.getHeight() + (int) (0.1 * fm.getHeight()));
                    graphics.setColor(color);
                    graphics.drawString(text, x, y + fm.getHeight() - fm.getDescent() + (int) (0.05 * fm.getHeight()));
                }
                graphics.setColor(color);
                graphics.fillRect((int) dataportDownloadMenu.getMenuItemX(index), (int) (menuItemY + offset), (int) dataportDownloadMenu.getMenuItemWidth(index), (int) dataportDownloadMenu.getMenuItemVisibleHeight(index));
                graphics.drawRect((int) dataportDownloadMenu.getMenuItemX(index), (int) (menuItemY + offset), (int) dataportDownloadMenu.getMenuItemWidth(), (int) dataportDownloadMenu.getMenuItemVisibleHeight(index));


            }
        }

        graphics.dispose();
        BufferedImage transformed = ImageTransformHelper.transform(bufferedImage, dataportDownloadMenu);
        graphics = transformed.createGraphics();
        graphics.setColor(Color.WHITE);
        if (Locale.forLanguageTag("ru").equals(LocaleService.getCurrentLocale())) {
            graphics.setFont(new Font("Eurostile-Roman", Font.BOLD, (int) (dataportDownloadMenu.getFontSize())));
        } else {
//                    graphics.setFont(new Font("Eurostile-Roman", Font.BOLD, (int) (downloadMenu.getFontSize())));
            graphics.setFont(new Font("Euro Caps", Font.BOLD, (int) (dataportDownloadMenu.getFontSize())));
        }
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        final FontMetrics fm = graphics.getFontMetrics();
        graphics.drawString("Move the mousecursor over the download arrow icon for a rescan", (int) 10, (int) 10 + fm.getHeight() - fm.getDescent() + (int) (0.05 * fm.getHeight()));
        return transformed;
//        return bufferedImage1;
//        final WritableImage overlayImage1 = SwingFXUtils.toFXImage(bufferedImage1, null);
//        overlayImage = overlayImage1;
//        renderCache.put(String.valueOf(downloadMenu.isHasWarning()) + downloadMenu.getScrollBar().getPosition(), new Render(isFullyRendered.get(), overlayImage1));
    }


    public static BufferedImage renderMenu(final BartenderTradeMenu bartenderTradeMenu) {
        final BufferedImage bufferedImage = new BufferedImage((int) bartenderTradeMenu.getContentWidth(), (int) bartenderTradeMenu.getContentHeight(), BufferedImage.TYPE_4BYTE_ABGR);
        final Graphics2D graphics = bufferedImage.createGraphics();

        final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_BARTENDER_COLOR, "0xb3b3b3ff"));
        final Color color = new Color((float) preference.getRed(),
                (float) preference.getGreen(),
                (float) preference.getBlue(),
                (float) preference.getOpacity());
        graphics.setColor(color);

        if (Locale.forLanguageTag("ru").equals(LocaleService.getCurrentLocale())) {
            graphics.setFont(new Font("Eurostile-Roman", Font.PLAIN, (int) (bartenderTradeMenu.getHeaderFontSize())));
        } else {
            graphics.setFont(new Font("Euro Caps", Font.PLAIN, (int) (bartenderTradeMenu.getHeaderFontSize())));
        }
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

//        final Rectangle rectangle = Boolean.TRUE.equals((bartenderMenu.getSubMenu())) ? bartenderMenu.getSubMenuEntry() : bartenderMenu.getMenuEntry();

//        final String text = bartenderMenu.getSubMenu().toString();
        final FontMetrics fmHeader = graphics.getFontMetrics();

        if (!bartenderTradeMenu.getVisibleAssets().stream().allMatch(Asset.UNKNOWN::equals)) {
            graphics.drawString("FLEETCARRIER", bartenderTradeMenu.getFleetCarrierHeaderPosition().x + ((135 - fmHeader.stringWidth("FLEETCARRIER")) / 2), bartenderTradeMenu.getFleetCarrierHeaderPosition().y + fmHeader.getHeight() - fmHeader.getDescent() + (int) (0.05 * fmHeader.getHeight()));
            graphics.drawString("WISHLIST", bartenderTradeMenu.getWishlistHeaderPosition().x + ((135 - fmHeader.stringWidth("WISHLIST")) / 2), bartenderTradeMenu.getWishlistHeaderPosition().y + fmHeader.getHeight() - fmHeader.getDescent() + (int) (0.05 * fmHeader.getHeight()));
            graphics.drawString("Move the mousecursor over the cocktail for a rescan (Trade)", (int) bartenderTradeMenu.getMenu().getX() + 10, (int) bartenderTradeMenu.getMenu().getY() + 10 + fmHeader.getHeight() - fmHeader.getDescent() + (int) (0.05 * fmHeader.getHeight()));
        }
        if (Locale.forLanguageTag("ru").equals(LocaleService.getCurrentLocale())) {
            graphics.setFont(new Font("Eurostile-Roman", Font.PLAIN, (int) (bartenderTradeMenu.getFontSize())));
        } else {
            graphics.setFont(new Font("Euro Caps", Font.PLAIN, (int) (bartenderTradeMenu.getFontSize())));
        }

        final FontMetrics fm = graphics.getFontMetrics();
        bartenderTradeMenu.visibleAssets.forEach(asset -> {
            if (!asset.isUnknown()) {
//                final Rectangle rectangle = bartenderMenu.getMenuItem(asset);
//                graphics.drawRect((int) rectangle.getX(), (int) rectangle.getY(), (int) rectangle.getWidth(), (int) rectangle.getHeight());
                final String fcValue = StorageService.getMaterialStorage(asset).getFleetCarrierValue().toString();
                final String wlValue = WishlistService.getAllWishlistsCount(asset).toString();
                graphics.drawString(fcValue, bartenderTradeMenu.getFleetCarrierTextPosition(asset).x + ((135 - fm.stringWidth(fcValue)) / 2), bartenderTradeMenu.getFleetCarrierTextPosition(asset).y + fm.getHeight() - fm.getDescent() + (int) (0.05 * fm.getHeight()));
                graphics.drawString(wlValue, bartenderTradeMenu.getWishlistTextPosition(asset).x + ((135 - fm.stringWidth(wlValue)) / 2), bartenderTradeMenu.getWishlistTextPosition(asset).y + fm.getHeight() - fm.getDescent() + (int) (0.05 * fm.getHeight()));
            }
        });
        //debugging
//         graphics.setColor(Color.RED);
//        graphics.drawRect( (int)bartenderMenu.getMenu().getX() + bartenderMenu.getSubMenuDetectionLeftPixel().x -1,  (int)bartenderMenu.getMenu().getY() + bartenderMenu.getSubMenuDetectionLeftPixel().y -1, 3,3);
//        graphics.drawRect( (int)bartenderMenu.getMenu().getX() + bartenderMenu.getSubMenuDetectionRightPixel().x -1, (int)bartenderMenu.getMenu().getY() +  bartenderMenu.getSubMenuDetectionRightPixel().y -1, 3,3);
//        graphics.drawRect( (int)bartenderMenu.getMenu().getX() + bartenderMenu.getSellMenuDetectionLeftPixel().x -1,  (int)bartenderMenu.getMenu().getY() + bartenderMenu.getSellMenuDetectionLeftPixel().y -1, 3,3);
//        graphics.drawRect( (int)bartenderMenu.getMenu().getX() + bartenderMenu.getSellMenuDetectionRightPixel().x -1, (int)bartenderMenu.getMenu().getY() +  bartenderMenu.getSellMenuDetectionRightPixel().y -1, 3,3);
//        graphics.drawRect((int) bartenderMenu.getMenu().getX(), (int) bartenderMenu.getMenu().getY(), (int) bartenderMenu.getMenu().getWidth() - 1, (int) bartenderMenu.getMenu().getHeight() - 1);
        graphics.dispose();
        return bufferedImage;
    }

    public static BufferedImage renderMenu(final BartenderSellMenu bartenderSellMenu, java.util.List<OdysseyMaterial> goods, java.util.List<OdysseyMaterial> assets, java.util.List<OdysseyMaterial> datas) {

        final BufferedImage bufferedImage = new BufferedImage((int) bartenderSellMenu.getContentWidth(), (int) bartenderSellMenu.getContentHeight(), BufferedImage.TYPE_4BYTE_ABGR);
        final Graphics2D graphics = bufferedImage.createGraphics();

        final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_BARTENDER_COLOR, "0xb3b3b3ff"));
        final Color color = new Color((float) preference.getRed(),
                (float) preference.getGreen(),
                (float) preference.getBlue(),
                (float) preference.getOpacity());
        graphics.setColor(color);
//        graphics.drawRect((int) bartenderSellMenu.getVisibleViewPortRect().getX(),
//                (int) bartenderSellMenu.getVisibleViewPortRect().getY(),
//                (int) bartenderSellMenu.getVisibleViewPortRect().getWidth(),
//                (int) bartenderSellMenu.getVisibleViewPortRect().getHeight());
//        Rectangle menuItemsRect = bartenderSellMenu.getMenuItemsRect(goods, assets, datas);
//        graphics.drawRect((int) menuItemsRect.getX() + 2,
//                (int) menuItemsRect.getY(),
//                (int) menuItemsRect.getWidth(),
//                (int) menuItemsRect.getHeight());
        if (Locale.forLanguageTag("ru").equals(LocaleService.getCurrentLocale())) {
            graphics.setFont(new Font("Eurostile-Roman", Font.PLAIN, (int) (bartenderSellMenu.getHeaderFontSize())));
        } else {
            graphics.setFont(new Font("Euro Caps", Font.PLAIN, (int) (bartenderSellMenu.getHeaderFontSize())));
        }
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

//        final Rectangle rectangle = Boolean.TRUE.equals((bartenderMenu.getSubMenu())) ? bartenderMenu.getSubMenuEntry() : bartenderMenu.getMenuEntry();

//        final String text = bartenderMenu.getSubMenu().toString();
        final FontMetrics fmHeader = graphics.getFontMetrics();

//        if (!bartenderTradeMenu.getVisibleAssets().stream().allMatch(Asset.UNKNOWN::equals)) {
//            graphics.drawString("FLEETCARRIER", bartenderTradeMenu.getFleetCarrierHeaderPosition().x + ((135 - fmHeader.stringWidth("FLEETCARRIER")) / 2), bartenderTradeMenu.getFleetCarrierHeaderPosition().y + fmHeader.getHeight() - fmHeader.getDescent() + (int) (0.05 * fmHeader.getHeight()));
//            graphics.drawString("WISHLIST", bartenderTradeMenu.getWishlistHeaderPosition().x + ((135 - fmHeader.stringWidth("WISHLIST")) / 2), bartenderTradeMenu.getWishlistHeaderPosition().y + fmHeader.getHeight() - fmHeader.getDescent() + (int) (0.05 * fmHeader.getHeight()));
        graphics.drawString("Move the mousecursor over the cocktail for a rescan (Sell)", (int) bartenderSellMenu.getMenu().getX() + 10, (int) bartenderSellMenu.getMenu().getY() + 10 + fmHeader.getHeight() - fmHeader.getDescent() + (int) (0.05 * fmHeader.getHeight()));
//        }
        if (Locale.forLanguageTag("ru").equals(LocaleService.getCurrentLocale())) {
            graphics.setFont(new Font("Eurostile-Roman", Font.PLAIN, (int) (bartenderSellMenu.getFontSize())));
        } else {
            graphics.setFont(new Font("Euro Caps", Font.PLAIN, (int) (bartenderSellMenu.getFontSize())));
        }

        final FontMetrics fm = graphics.getFontMetrics();

        graphics.setStroke(new BasicStroke(2));
        for (int index = 0; index < assets.size(); index++) {
            OdysseyMaterial material = assets.get(index);
            if (bartenderSellMenu.isMenuItemVisible(material, index, goods, assets, datas)) {
                setColor(graphics, material);
                double offset = bartenderSellMenu.getItemY(material, index, goods, assets, datas) < bartenderSellMenu.getVisibleViewPortRect().getY() ? bartenderSellMenu.getItemHeight(material, index) - bartenderSellMenu.getMenuItemVisibleHeight(material, index, goods, assets, datas) : 0;
                graphics.drawRect((int) bartenderSellMenu.getItemX(material, index),
                        (int) bartenderSellMenu.getItemY(material, index, goods, assets, datas) + (int) offset,
                        (int) bartenderSellMenu.getItemWidth(material, index),
                        (int) bartenderSellMenu.getMenuItemVisibleHeight(material, index, goods, assets, datas));
                drawName(bartenderSellMenu, graphics, material, index, goods, assets, datas, (int) offset, (int) bartenderSellMenu.getMenuItemVisibleHeight(material, index, goods, assets, datas));
            }
        }
        for (int index = 0; index < goods.size(); index++) {
            OdysseyMaterial material = goods.get(index);
            if (bartenderSellMenu.isMenuItemVisible(material, index, goods, assets, datas)) {
                setColor(graphics, material);
                double offset = bartenderSellMenu.getItemY(material, index, goods, assets, datas) < bartenderSellMenu.getVisibleViewPortRect().getY() ? bartenderSellMenu.getItemHeight(material, index) - bartenderSellMenu.getMenuItemVisibleHeight(material, index, goods, assets, datas) : 0;
                graphics.drawRect((int) bartenderSellMenu.getItemX(material, index),
                        (int) bartenderSellMenu.getItemY(material, index, goods, assets, datas) + (int) offset,
                        (int) bartenderSellMenu.getItemWidth(material, index),
                        (int) bartenderSellMenu.getMenuItemVisibleHeight(material, index, goods, assets, datas));
                drawName(bartenderSellMenu, graphics, material, index, goods, assets, datas, (int) offset, (int) bartenderSellMenu.getMenuItemVisibleHeight(material, index, goods, assets, datas));
            }
        }
        for (int index = 0; index < datas.size(); index++) {
            OdysseyMaterial material = datas.get(index);
            if (bartenderSellMenu.isMenuItemVisible(material, index, goods, assets, datas)) {
                setColor(graphics, material);
                double offset = bartenderSellMenu.getItemY(material, index, goods, assets, datas) < bartenderSellMenu.getVisibleViewPortRect().getY() ? bartenderSellMenu.getItemHeight(material, index) - bartenderSellMenu.getMenuItemVisibleHeight(material, index, goods, assets, datas) : 0;
                graphics.drawRect((int) bartenderSellMenu.getItemX(material, index),
                        (int) bartenderSellMenu.getItemY(material, index, goods, assets, datas) + (int) offset,
                        (int) bartenderSellMenu.getItemWidth(material, index),
                        (int) bartenderSellMenu.getMenuItemVisibleHeight(material, index, goods, assets, datas));
                drawName(bartenderSellMenu, graphics, material, index, goods, assets, datas, (int) offset, (int) bartenderSellMenu.getMenuItemVisibleHeight(material, index, goods, assets, datas));
            }
        }

//        bartenderTradeMenu.visibleAssets.forEach(asset -> {
//            if (!asset.isUnknown()) {
////                final Rectangle rectangle = bartenderMenu.getMenuItem(asset);
////                graphics.drawRect((int) rectangle.getX(), (int) rectangle.getY(), (int) rectangle.getWidth(), (int) rectangle.getHeight());
//                final String fcValue = StorageService.getMaterialStorage(asset).getFleetCarrierValue().toString();
//                final String wlValue = WishlistService.getAllWishlistsCount(asset).toString();
//                graphics.drawString(fcValue, bartenderTradeMenu.getFleetCarrierTextPosition(asset).x + ((135 - fm.stringWidth(fcValue)) / 2), bartenderTradeMenu.getFleetCarrierTextPosition(asset).y + fm.getHeight() - fm.getDescent() + (int) (0.05 * fm.getHeight()));
//                graphics.drawString(wlValue, bartenderTradeMenu.getWishlistTextPosition(asset).x + ((135 - fm.stringWidth(wlValue)) / 2), bartenderTradeMenu.getWishlistTextPosition(asset).y + fm.getHeight() - fm.getDescent() + (int) (0.05 * fm.getHeight()));
//            }
//        });
        //debugging
//         graphics.setColor(Color.RED);
//        graphics.drawRect( (int)bartenderMenu.getMenu().getX() + bartenderMenu.getSubMenuDetectionLeftPixel().x -1,  (int)bartenderMenu.getMenu().getY() + bartenderMenu.getSubMenuDetectionLeftPixel().y -1, 3,3);
//        graphics.drawRect( (int)bartenderMenu.getMenu().getX() + bartenderMenu.getSubMenuDetectionRightPixel().x -1, (int)bartenderMenu.getMenu().getY() +  bartenderMenu.getSubMenuDetectionRightPixel().y -1, 3,3);
//        graphics.drawRect( (int)bartenderMenu.getMenu().getX() + bartenderMenu.getSellMenuDetectionLeftPixel().x -1,  (int)bartenderMenu.getMenu().getY() + bartenderMenu.getSellMenuDetectionLeftPixel().y -1, 3,3);
//        graphics.drawRect( (int)bartenderMenu.getMenu().getX() + bartenderMenu.getSellMenuDetectionRightPixel().x -1, (int)bartenderMenu.getMenu().getY() +  bartenderMenu.getSellMenuDetectionRightPixel().y -1, 3,3);
//        graphics.drawRect((int) bartenderMenu.getMenu().getX(), (int) bartenderMenu.getMenu().getY(), (int) bartenderMenu.getMenu().getWidth() - 1, (int) bartenderMenu.getMenu().getHeight() - 1);
        graphics.dispose();
        return bufferedImage;
    }//942 1020 1170 1248

//    private static void drawName(BartenderSellMenu bartenderSellMenu, Graphics2D graphics, OdysseyMaterial material, int i, java.util.List<OdysseyMaterial> goods, java.util.List<OdysseyMaterial> assets, java.util.List<OdysseyMaterial> datas, int offset) {
//        String text = getLocalizedStringForCurrentLocale(material);
//        final FontMetrics fm = graphics.getFontMetrics();
//        final Rectangle2D rect = fm.getStringBounds(text, graphics);
//        int x = (int) bartenderSellMenu.getItemX(material, i) + (int) bartenderSellMenu.getItemWidth(material, i) / 2;

    /// /        int y = (int) bartenderSellMenu.getItemY(material, i, goods, assets, datas) + offset + fm.getHeight() - fm.getDescent() + (int) (0.05 * fm.getHeight());
//        int y = (int) bartenderSellMenu.getItemY(material, i, goods, assets, datas) + offset + fm.getHeight() - fm.getDescent() + (int)(bartenderSellMenu.getItemHeight(material, i) / 2) - (fm.getHeight() / 2);
//
//        graphics.setColor(Color.BLACK);
//        graphics.fillRect(x - fm.getAscent(), y - (int)(bartenderSellMenu.getItemHeight(material, i) / 2) + (fm.getHeight() / 2) - (int) (0.1 * fm.getHeight()),
//                (int) rect.getWidth() + fm.getAscent() * 2,
//                (int) fm.getHeight() + (int) (0.1 * fm.getHeight()));
//
//        setColor(graphics, material);
//        graphics.drawString(text, x, y);
//    }
    private static void drawName(
            BartenderSellMenu bartenderSellMenu,
            Graphics2D graphics,
            OdysseyMaterial material,
            int index,
            java.util.List<OdysseyMaterial> goods,
            java.util.List<OdysseyMaterial> assets,
            java.util.List<OdysseyMaterial> datas,
            int offset,
            int visibleHeight) {
        if(!PreferencesService.getPreference(PreferenceConstants.ENABLE_BARTENDER_SELL_NAMES_AR, true)){
            return;
        }
        String text = getLocalizedStringForCurrentLocale(material);

        FontMetrics fm = graphics.getFontMetrics();
        Rectangle2D rect = fm.getStringBounds(text, graphics);
        int itemX = (int) bartenderSellMenu.getItemX(material, index);
        int itemY = (int) bartenderSellMenu.getItemY(material, index, goods, assets, datas) + offset;
        int itemWidth = (int) bartenderSellMenu.getItemWidth(material, index);
        int itemHeight = (int) bartenderSellMenu.getItemHeight(material, index);

        // Horizontal center (same as your original code)
        int x = itemX + itemWidth / 2;

        // Vertically center the text baseline
        int y = itemY + (itemHeight - fm.getHeight()) / 2 + fm.getAscent();

        int paddingX = fm.getAscent();
        int paddingY = (int) (0.1 * fm.getHeight());

        int boxHeight = fm.getHeight() + paddingY * 2;
        int boxY = itemY + (itemHeight - boxHeight) / 2;
        if (visibleHeight > boxHeight) {
            graphics.setColor(Color.BLACK);
            graphics.fillRect(
                    x - paddingX,
                    boxY,
                    (int) rect.getWidth() + paddingX * 2,
                    boxHeight
            );
            setColor(graphics, material);
            graphics.drawString(text, x, y);
        }
    }

    /**
     * Marks missions that reward a material on a wishlist. Other rewards are left unmarked.
     */
    public static BufferedImage renderMenu(final MissionRewardMenu missionRewardMenu, final java.util.List<MissionReward> rewards) {
        final BufferedImage bufferedImage = new BufferedImage(missionRewardMenu.getContentWidth(), missionRewardMenu.getContentHeight(), BufferedImage.TYPE_4BYTE_ABGR);
        final Graphics2D graphics = bufferedImage.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        final String fontName = Locale.forLanguageTag("ru").equals(LocaleService.getCurrentLocale()) ? "Eurostile-Roman" : "Euro Caps";
        final int stroke = (int) Math.max(2, Math.round(3 * missionRewardMenu.getScale()));
        graphics.setStroke(new BasicStroke(stroke));
        for (final MissionReward reward : rewards) {
            final String amounts = getWishlistAmounts(reward.material());
            if (amounts == null) {
                continue;
            }
            final java.awt.Rectangle row = missionRewardMenu.getRow(reward.iconY()).getAwtRectangle().getBounds();
            graphics.setColor(getWishlistColor());
            graphics.drawRect(row.x, row.y, row.width, row.height);
            drawWishlistLabel(graphics, missionRewardMenu, reward.iconY(), amounts, fontName);
        }
        graphics.dispose();
        return bufferedImage;
    }

    /**
     * Owned and required amount of a material, or null if it is not on a wishlist.
     */
    private static String getWishlistAmounts(final Material material) {
        return switch (material) {
            case OdysseyMaterial odysseyMaterial when WishlistService.isMaterialOnWishlist(odysseyMaterial) -> {
                final Storage storage = StorageService.getMaterialStorage(odysseyMaterial);
                yield storage.getTotalValue()
                        + (storage.getBackPackValue() > 0 ? "(" + storage.getBackPackValue() + ")" : "")
                        + "/" + WishlistService.getAllWishlistsCount(odysseyMaterial);
            }
            case HorizonsMaterial horizonsMaterial -> {
                //the required amount depends on the engineer rank, it also includes experimental effects
                final IntegerRange required = WishlistService.getAllWishlistsCount(horizonsMaterial);
                yield required.max() == 0 ? null : StorageService.getMaterialCount(horizonsMaterial)
                        + "/" + required.min() + (required.min().equals(required.max()) ? "" : "-" + required.max());
            }
            case null, default -> null;
        };
    }

    private static void drawWishlistLabel(final Graphics2D graphics, final MissionRewardMenu missionRewardMenu, final int iconY, final String amounts, final String fontName) {
        final String text = LocaleService.getLocalizedStringForCurrentLocale("ar.overlay.wishlist") + " - " + amounts;
        final java.awt.Rectangle label = missionRewardMenu.getLabel(iconY).getAwtRectangle().getBounds();
        final int padding = (int) (6 * missionRewardMenu.getScale());
        final int availableWidth = label.width - padding * 2;
        graphics.setFont(new Font(fontName, Font.BOLD, (int) missionRewardMenu.getFontSize()));
        final int preferredWidth = graphics.getFontMetrics().stringWidth(text);
        if (preferredWidth > availableWidth) {
            //shrink to fit, the label must not cover the text that is read from the screen
            graphics.setFont(graphics.getFont().deriveFont((float) (missionRewardMenu.getFontSize() * availableWidth / preferredWidth)));
        }
        final FontMetrics fm = graphics.getFontMetrics();
        final int textX = label.x + label.width - padding - fm.stringWidth(text);
        graphics.setColor(Color.BLACK);
        graphics.fillRect(textX - padding, label.y, label.x + label.width - textX + padding, label.height);
        graphics.setColor(getWishlistColor());
        graphics.drawString(text, textX, label.y + (label.height - fm.getHeight()) / 2 + fm.getAscent());
    }

    private static @NonNull String getLocalizedStringForCurrentLocale(OdysseyMaterial material) {
        return LocaleService.getLocalizedStringForCurrentLocale(material.getLocalizationKey());
    }

    private static Color getWishlistColor() {
        final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_WISHLIST_COLOR, javafx.scene.paint.Color.LIME.toString()));
        return new Color((float) preference.getRed(),
                (float) preference.getGreen(),
                (float) preference.getBlue(),
                (float) preference.getOpacity());
    }

    private static void setColor(Graphics2D graphics, OdysseyMaterial material) {
        final Color color;
        if (WishlistService.isMaterialOnWishlist(material)) {
            color = getWishlistColor();
        } else if (OdysseyBlueprintConstants.isEngineeringOrBlueprintIngredientWithOverride(material)) {
            final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_BLUEPRINT_COLOR, javafx.scene.paint.Color.BLUE.toString()));
            color = new Color((float) preference.getRed(),
                    (float) preference.getGreen(),
                    (float) preference.getBlue(),
                    (float) preference.getOpacity());
        } else if (material.isPowerplay()) {
            final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_POWERPLAY_COLOR, javafx.scene.paint.Color.PURPLE.toString()));
            color = new Color((float) preference.getRed(),
                    (float) preference.getGreen(),
                    (float) preference.getBlue(),
                    (float) preference.getOpacity());
        } else {
            final javafx.scene.paint.Color preference = javafx.scene.paint.Color.valueOf(PreferencesService.getPreference(PreferenceConstants.AR_IRRELEVANT_COLOR, javafx.scene.paint.Color.RED.toString()));
            color = new Color((float) preference.getRed(),
                    (float) preference.getGreen(),
                    (float) preference.getBlue(),
                    (float) preference.getOpacity());
        }
        graphics.setColor(color);
    }
}
