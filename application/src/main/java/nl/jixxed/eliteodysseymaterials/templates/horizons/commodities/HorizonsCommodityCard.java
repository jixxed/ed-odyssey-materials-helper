/*
 * Copyright (c) 2026 Jixxed
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package nl.jixxed.eliteodysseymaterials.templates.horizons.commodities;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.enums.*;
import nl.edomh.core.service.*;
import nl.edomh.core.service.event.*;
import nl.edomh.ui.shared.builder.BoxBuilder;
import nl.edomh.ui.shared.builder.EdAwesomeIconViewPaneBuilder;
import nl.edomh.ui.shared.builder.LabelBuilder;
import nl.edomh.ui.shared.builder.ResizableImageViewBuilder;
import nl.edomh.core.domain.ApplicationState;
import nl.edomh.ui.shared.templates.destroyables.*;
import nl.jixxed.eliteodysseymaterials.enums.HorizonsCommoditiesShow;
import nl.jixxed.eliteodysseymaterials.enums.HorizonsCommoditiesSort;
import nl.edomh.ui.shared.service.ImageService;
import nl.edomh.ui.shared.service.MaterialService;
import nl.jixxed.eliteodysseymaterials.domain.CommoditiesSearch;
import nl.edomh.ui.shared.helper.ScalingHelper;
import nl.edomh.ui.shared.service.event.AfterFontSizeSetEvent;
import nl.jixxed.eliteodysseymaterials.service.event.HorizonsCommoditiesSearchEvent;
import nl.edomh.ui.shared.templates.components.EdAwesomeIconViewPane;
import nl.edomh.ui.shared.templates.components.GrowingRegion;
import nl.edomh.core.enums.EdAwesomeIcon;
import nl.edomh.ui.shared.templates.components.edfont.EdAwesomeIconView;

import java.math.BigInteger;
import java.util.Arrays;

@Slf4j
public class HorizonsCommodityCard extends DestroyableStackPane implements DestroyableEventTemplate {
    private CommoditiesSearch commoditiesSearch;
    @Getter
    private Integer fleetCarrierAmount;
    @Getter
    private Integer squadronCarrierAmount;
    @Getter
    private Integer shipAmount;
    private DestroyableLabel fleetCarrierAmountLabel;
    private DestroyableLabel shipAmountLabel;
    private DestroyableLabel squadronCarrierAmountLabel;
    private EdAwesomeIconViewPane bracket1SellImage;
    private EdAwesomeIconViewPane bracket3SellImage;
    private EdAwesomeIconViewPane bracket1BuyImage;
    private EdAwesomeIconViewPane bracket3BuyImage;
    @Getter
    private final Commodity commodity;

    private DestroyableLabel stationBuy;
    private DestroyableLabel stationSell;
    private DestroyableHBox market;
    private DestroyableLabel stationBuyArrow;
    private DestroyableLabel stationSellArrow;
    private DestroyableResizableImageView rareImage;

    public HorizonsCommodityCard(final Commodity commodity) {
        this.commodity = commodity;
        final HorizonsCommoditiesSort materialSort = HorizonsCommoditiesSort.valueOf(PreferencesService.getPreference("search.commodities.sort", "ALPHABETICAL"));
        final HorizonsCommoditiesShow filter = HorizonsCommoditiesShow.valueOf(PreferencesService.getPreference("search.commodities.filter", "ALL"));
        commoditiesSearch = new CommoditiesSearch("", materialSort, filter);
        initComponents();
        initEventHandling();
    }

    @Override
    public void initComponents() {
        this.getStyleClass().add("commodity-card");
        if (GameVersion.LIVE.equals(this.commodity.getGameVersion())) {
            this.pseudoClassStateChanged(PseudoClass.getPseudoClass("live"), true);
        }
        EdAwesomeIconViewPane typeImage = EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClass("commodity-image")
                .withIcons(Arrays.stream(this.commodity.getCommodityType().getIcons()).map(icon -> new EdAwesomeIconView(icon, "2.5em")).toArray(EdAwesomeIconView[]::new))
                .build();
//        typeImage.getCssMetaData().forEach(System.out::println);
//        typeImage.getChildren().getFirst().getCssMetaData().forEach(System.out::println);
//        DestroyableResizableImageView typeImage = ResizableImageViewBuilder.builder()
//                .withStyleClass("image")
//                .withImage(this.commodity.getCommodityType().getImagePath())
//                .build();
        DestroyableLabel nameLabel = LabelBuilder.builder()
                .withStyleClass("name")
                .withText(this.commodity.getLocalizationKey())
                .build();
        DestroyableLabel categoryLabel = LabelBuilder.builder()
                .withStyleClass("category")
                .withText(this.commodity.getCommodityType().getLocalizationKey())
                .build();
        this.fleetCarrierAmountLabel = LabelBuilder.builder()
                .withStyleClass("fleetcarrier-amount")
                .build();
        this.squadronCarrierAmountLabel = LabelBuilder.builder()
                .withStyleClass("squadroncarrier-amount")
                .build();
        this.shipAmountLabel = LabelBuilder.builder()
                .withStyleClass("ship-amount")
                .build();
        var fleetCarrierImage = EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClass("icon")
                .withIcons(EdAwesomeIcon.OTHER_CARRIER_SIMPLE)
                .build();
        var shipImage = EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClass("icon")
                .withIcons(EdAwesomeIcon.SHIPS_SHIP_1, EdAwesomeIcon.SHIPS_SHIP_2)
                .build();
        var squadronImage = EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClass("icon")
                .withIcons(EdAwesomeIcon.SQUADRON_CARRIER)
                .build();

        var coriolisImage = EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClass("icon")
                .withIcons(EdAwesomeIcon.STATION_CORIOLIS)
                .build();

        this.bracket1SellImage = EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClasses("icon")
                .withIcons(EdAwesomeIcon.OTHER_STOCK_BRACKET_LOW)
                .build();
        this.bracket3SellImage = EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClasses("icon")
                .withIcons(EdAwesomeIcon.OTHER_STOCK_BRACKET_HIGH)
                .build();
        this.bracket1BuyImage = EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClasses("icon")
                .withIcons(EdAwesomeIcon.OTHER_STOCK_BRACKET_LOW)
                .build();
        this.bracket3BuyImage = EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClasses("icon")
                .withIcons(EdAwesomeIcon.OTHER_STOCK_BRACKET_HIGH)
                .build();
        this.bracket1SellImage.addBinding(this.bracket1SellImage.managedProperty(), this.bracket1SellImage.visibleProperty());
        this.bracket3SellImage.addBinding(this.bracket3SellImage.managedProperty(), this.bracket3SellImage.visibleProperty());
        this.bracket1BuyImage.addBinding(this.bracket1BuyImage.managedProperty(), this.bracket1BuyImage.visibleProperty());
        this.bracket3BuyImage.addBinding(this.bracket3BuyImage.managedProperty(), this.bracket3BuyImage.visibleProperty());
        this.stationBuy = LabelBuilder.builder()
                .withStyleClass("station-amount-buy")
                .withNonLocalizedText("0")
                .build();
        this.stationSell = LabelBuilder.builder()
                .withStyleClass("station-amount-sell")
                .withNonLocalizedText("0")
                .build();
        this.stationBuyArrow = LabelBuilder.builder()
                .withStyleClass("station-arrow")
                .withNonLocalizedText("→")
                .build();
        this.stationSellArrow = LabelBuilder.builder()
                .withStyleClass("station-arrow")
                .withNonLocalizedText("→")
                .build();
        final DestroyableHBox buy = BoxBuilder.builder()
                .withStyleClass("station-box")
                .withNodes(new GrowingRegion(), bracket1BuyImage, bracket3BuyImage, stationBuy)
                .buildHBox();
        final DestroyableHBox sell = BoxBuilder.builder()
                .withStyleClass("station-box")
                .withNodes(stationSell, bracket1SellImage, bracket3SellImage, new GrowingRegion())
                .buildHBox();
        this.market = BoxBuilder.builder()
                .withStyleClass("market")
                .withNodes(new GrowingRegion(), buy, stationBuyArrow, coriolisImage, stationSellArrow, sell, new GrowingRegion())
                .buildHBox();
        DestroyableHBox leftHBox = BoxBuilder.builder()
                .withNodes(fleetCarrierImage, this.fleetCarrierAmountLabel)
                .withStyleClass("ingredient-quantity-section")
                .buildHBox();
        DestroyableHBox bottomRightHBox = BoxBuilder.builder()
                .withNodes(this.squadronCarrierAmountLabel, squadronImage)
                .withStyleClass("ingredient-quantity-section")
                .buildHBox();
        DestroyableHBox topRightHBox = BoxBuilder.builder()
                .withNodes(this.shipAmountLabel, shipImage)
                .withStyleClass("ingredient-quantity-section")
                .buildHBox();
        updateQuantity();
        HBox.setHgrow(this.fleetCarrierAmountLabel, Priority.ALWAYS);
        this.fleetCarrierAmountLabel.addBinding(this.fleetCarrierAmountLabel.visibleProperty(), ApplicationState.getInstance().getFcMaterials());
        fleetCarrierImage.addBinding(fleetCarrierImage.visibleProperty(), ApplicationState.getInstance().getFcMaterials());
        DestroyableVBox nameAndCategory = BoxBuilder.builder()
                .withStyleClass("name-category")
                .withNodes(nameLabel, categoryLabel).buildVBox();
        DestroyableHBox firstLine = BoxBuilder.builder()
                .withStyleClass("name-line")
                .withNodes(typeImage, nameAndCategory, new GrowingRegion(), topRightHBox).buildHBox();
        firstLine.addBinding(firstLine.spacingProperty(), ScalingHelper.getPixelDoubleBindingFromEm(0.5));
        DestroyableHBox secondLine = BoxBuilder.builder()
                .withStyleClass("quantity-line")
                .withNodes(leftHBox, new GrowingRegion(), bottomRightHBox)
                .buildHBox();
        DestroyableVBox content = BoxBuilder.builder()
                .withStyleClass("card-content")
                .withNodes(firstLine, new GrowingRegion(), secondLine).buildVBox();
        if (this.commodity instanceof RareCommodity) {
            rareImage = ResizableImageViewBuilder.builder()
                    .withStyleClass("rare-image")
                    .withImage("nl/edomh/ui/shared/images/material/stock/rare_right.png")
                    .build();
            var rareContainer = BoxBuilder.builder()
                    .withStyleClass("rare-container")
                    .withNodes(new GrowingRegion(), rareImage).buildHBox();
            this.getNodes().add(rareContainer);
        }
        this.getNodes().add(content);
        this.getNodes().add(this.market);
        StackPane.setAlignment(market, Pos.BOTTOM_CENTER);
        updateStyle();
        MaterialService.addMaterialInfoPopOver(this, this.commodity, false, () -> 1);
        update();
    }

    @Override
    public void initEventHandling() {
        register(EventService.addListener(true, this, HorizonsCommoditiesSearchEvent.class, horizonsCommoditiesSearchEvent -> {
            commoditiesSearch = horizonsCommoditiesSearchEvent.getSearch();
            this.update();
        }));

        register(EventService.addListener(true, this, StorageEvent.class, storageEvent -> {
            if (storageEvent.getStoragePool().equals(StoragePool.FLEETCARRIER) || storageEvent.getStoragePool().equals(StoragePool.SQUADRONCARRIER) || storageEvent.getStoragePool().equals(StoragePool.SHIP)) {
                updateQuantity();
                this.update();
            }
        }));

        register(EventService.addListener(true, this, MarketUpdatedEvent.class, marketUpdatedEvent -> {
            updateQuantity();
            updateStyle();
        }));

        register(EventService.addListener(true, this, AfterFontSizeSetEvent.class, fontSizeEvent -> {
            if (this.commodity instanceof RareCommodity) {
                rareImage.setImage(ImageService.getImage("nl/edomh/ui/shared/images/material/stock/rare_right.png"));
                rareImage.requestLayout();
            }
        }));
    }

    private void update() {
        boolean visible = HorizonsCommoditiesShow.getFilter(commoditiesSearch).test(this) &&
                (commoditiesSearch.getQuery().isBlank()
                        || LocaleService.getLocalizedStringForCurrentLocale(commodity.getLocalizationKey()).toLowerCase(LocaleService.getCurrentLocale()).contains(commoditiesSearch.getQuery().toLowerCase(LocaleService.getCurrentLocale()))
                        || LocaleService.getLocalizedStringForCurrentLocale(commodity.getCommodityType().getLocalizationKey()).toLowerCase(LocaleService.getCurrentLocale()).contains(commoditiesSearch.getQuery().toLowerCase(LocaleService.getCurrentLocale()))
                        || LocaleService.getLocalizedStringForCurrentLocale(commodity.getDescriptionLocalizationKey()).toLowerCase(LocaleService.getCurrentLocale()).contains(commoditiesSearch.getQuery().toLowerCase(LocaleService.getCurrentLocale())));
        this.setVisible(visible);
        this.setManaged(visible);
    }

    private void updateQuantity() {
        this.squadronCarrierAmount = (StorageService.getCommodityCount(this.commodity, StoragePool.SQUADRONCARRIER));
        this.fleetCarrierAmount = (StorageService.getCommodityCount(this.commodity, StoragePool.FLEETCARRIER));
        this.shipAmount = (StorageService.getCommodityCount(this.commodity, StoragePool.SHIP));
        this.fleetCarrierAmountLabel.setText(this.fleetCarrierAmount.toString());
        this.shipAmountLabel.setText(this.shipAmount.toString());
        this.squadronCarrierAmountLabel.setText(this.squadronCarrierAmount.toString());
        this.stationBuy.setText(MarketService.getMarketItem(this.commodity).map(marketItem -> marketItem.demand().equals(BigInteger.ONE) ? "∞" : marketItem.demand().toString()).orElse("0"));
        this.stationSell.setText(MarketService.getMarketItem(this.commodity).map(marketItem -> marketItem.stock().toString()).orElse("0"));

    }

    private void updateStyle() {
        final boolean sells = MarketService.sells(commodity);
        final boolean buys = MarketService.buys(commodity);

        this.pseudoClassStateChanged(PseudoClass.getPseudoClass("sells"), sells);
        this.pseudoClassStateChanged(PseudoClass.getPseudoClass("buys"), buys);

        MarketService.getMarketItem(this.commodity).ifPresentOrElse(marketItem -> {
            final boolean buyIsZero = stationBuy.getText().equals("0");
            final boolean sellIsZero = stationSell.getText().equals("0");
            this.market.setVisible(!buyIsZero || !sellIsZero);
            this.stationBuyArrow.setVisible(!buyIsZero);
            this.stationSellArrow.setVisible(!sellIsZero);
            this.bracket1BuyImage.setVisible(!buyIsZero && marketItem.demandBracket().equals(BigInteger.ONE));
            this.bracket3BuyImage.setVisible(!buyIsZero && marketItem.demandBracket().equals(BigInteger.valueOf(3)));
            this.bracket1SellImage.setVisible(!sellIsZero && marketItem.stockBracket().equals(BigInteger.ONE));
            this.bracket3SellImage.setVisible(!sellIsZero && marketItem.stockBracket().equals(BigInteger.valueOf(3)));

            stationBuy.setVisible(!buyIsZero);
            stationSell.setVisible(!sellIsZero);

        }, () -> this.market.setVisible(false));

    }
}
