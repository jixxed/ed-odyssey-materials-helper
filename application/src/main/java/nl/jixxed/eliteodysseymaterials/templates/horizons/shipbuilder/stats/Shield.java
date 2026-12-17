/*
 * Copyright (c) 2026 Jixxed
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package nl.jixxed.eliteodysseymaterials.templates.horizons.shipbuilder.stats;

import javafx.css.PseudoClass;
import nl.edomh.core.enums.EdAwesomeIcon;
import nl.edomh.core.helper.Formatters;
import nl.edomh.ui.shared.builder.BoxBuilder;
import nl.edomh.ui.shared.builder.EdAwesomeIconViewPaneBuilder;
import nl.edomh.ui.shared.builder.LabelBuilder;
import nl.edomh.ui.shared.templates.components.EdAwesomeIconViewPane;
import nl.edomh.ui.shared.templates.components.GrowingRegion;
import nl.edomh.ui.shared.templates.destroyables.DestroyableLabel;
import nl.edomh.ui.shared.templates.destroyables.DestroyableStackPane;
import nl.edomh.ui.shared.templates.destroyables.DestroyableTemplate;
import nl.edomh.ui.shared.templates.destroyables.DestroyableVBox;

public class Shield extends DestroyableStackPane implements DestroyableTemplate {

    private final String color;
    private final String symbol;
    private final String type;
    //    private double raw;
    private double kinetic;
    private double thermal;
    private double caustic;
    private double explosive;
    private double plasma;
    private double absolute;
    private double antiXeno;
    //    private DestroyableLabel rawLabel;
    private DestroyableLabel kineticLabel;
    private DestroyableLabel thermalLabel;
    private DestroyableLabel causticLabel;
    private DestroyableLabel explosiveLabel;
    private DestroyableLabel plasmaLabel;
    private DestroyableLabel absoluteLabel;
    private DestroyableLabel antiXenoLabel;
    private EdAwesomeIconViewPane shieldImage;

    public Shield(String symbol, String color, String type) {
        this.color = color;
        this.symbol = symbol;
        this.type = type;
        initComponents();
    }

    @Override
    public void initComponents() {
        this.getStyleClass().add("shield-component-" + this.color);
        shieldImage = "armour".equals(type)
                ? EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClasses("shield-" + type, this.color)
                .withIcons(EdAwesomeIcon.SHIPS_ARMOUR_1, EdAwesomeIcon.SHIPS_ARMOUR_2)
                .build()
                : EdAwesomeIconViewPaneBuilder.builder()
                .withStyleClasses("shield-" + type, this.color)
                .withIcons(EdAwesomeIcon.SHIPS_SHIELDS_1, EdAwesomeIcon.SHIPS_SHIELDS_2)
                .build();
        shieldImage.pseudoClassStateChanged(PseudoClass.getPseudoClass(this.color), true);

        final DestroyableVBox shieldBox = BoxBuilder.builder()
                .withNodes(BoxBuilder.builder()
                        .withNodes(new GrowingRegion(), shieldImage, new GrowingRegion())
                        .buildHBox(), new GrowingRegion())
                .buildVBox();
        this.getNodes().add(shieldBox);
        final DestroyableVBox titleBox = BoxBuilder.builder()
                .withNodes(BoxBuilder.builder()
                        .withNodes(new GrowingRegion(), LabelBuilder.builder()
                                .withStyleClasses("shield-" + type + "-label-" + color, "shield-label-symbol")
                                .withNonLocalizedText(symbol)
                                .build(), new GrowingRegion())
                        .buildHBox(), new GrowingRegion())
                .buildVBox();
        this.getNodes().add(titleBox);

        DestroyableLabel kineticTitleLabel = LabelBuilder.builder()
                .withStyleClass("shield-label-" + color)
                .withText("ship.stats.shield.kinetic")
                .build();
        DestroyableLabel thermalTitleLabel = LabelBuilder.builder()
                .withStyleClass("shield-label-" + color)
                .withText("ship.stats.shield.thermal")
                .build();
        DestroyableLabel causticTitleLabel = LabelBuilder.builder()
                .withStyleClass("shield-label-" + color)
                .withText("ship.stats.shield.caustic")
                .build();
        DestroyableLabel explosiveTitleLabel = LabelBuilder.builder()
                .withStyleClass("shield-label-" + color)
                .withText("ship.stats.shield.explosive")
                .build();
        DestroyableLabel plasmaTitleLabel = LabelBuilder.builder()
                .withStyleClass("shield-label-" + color)
                .withText("ship.stats.shield.plasma")
                .build();
        DestroyableLabel absoluteTitleLabel = LabelBuilder.builder()
                .withStyleClass("shield-label-" + color)
                .withText("ship.stats.shield.absolute")
                .build();
        DestroyableLabel antiXenoTitleLabel = LabelBuilder.builder()
                .withStyleClass("shield-label-" + color)
                .withText("ship.stats.shield.antixeno")
                .build();

        kineticLabel = LabelBuilder.builder()
                .withNonLocalizedText("0")
                .build();
        thermalLabel = LabelBuilder.builder()
                .withNonLocalizedText("0")
                .build();
        causticLabel = LabelBuilder.builder()
                .withNonLocalizedText("0")
                .build();
        explosiveLabel = LabelBuilder.builder()
                .withNonLocalizedText("0")
                .build();
        plasmaLabel = LabelBuilder.builder()
                .withNonLocalizedText("0")
                .build();
        absoluteLabel = LabelBuilder.builder()
                .withNonLocalizedText("0")
                .build();
        antiXenoLabel = LabelBuilder.builder()
                .withNonLocalizedText("0")
                .build();

        final DestroyableVBox valuesBox = BoxBuilder.builder()
                .withStyleClass("shield-values")
                .withNodes(
                        BoxBuilder.builder()
                                .withNodes(causticTitleLabel, new GrowingRegion(), kineticTitleLabel)
                                .buildHBox(),
                        BoxBuilder.builder()
                                .withNodes(causticLabel, new GrowingRegion(), kineticLabel)
                                .buildHBox(),
                        new GrowingRegion(),
                        BoxBuilder.builder()
                                .withNodes(thermalTitleLabel, new GrowingRegion(), explosiveTitleLabel)
                                .buildHBox(),
                        BoxBuilder.builder()
                                .withNodes(thermalLabel, new GrowingRegion(), explosiveLabel)
                                .buildHBox(),
                        new GrowingRegion(),
                        BoxBuilder.builder()
                                .withNodes(plasmaTitleLabel, new GrowingRegion(), antiXenoTitleLabel)
                                .buildHBox(),
                        BoxBuilder.builder()
                                .withNodes(plasmaLabel, new GrowingRegion(), absoluteLabel, new GrowingRegion(), antiXenoLabel)
                                .buildHBox(),
                        new GrowingRegion(),
                        BoxBuilder.builder()
                                .withNodes(new GrowingRegion(), absoluteTitleLabel, new GrowingRegion())
                                .buildHBox()
                ).buildVBox();
        this.getNodes().add(valuesBox);
    }

//    @Override
//    public void initEventHandling() {
//        register(EventService.addListener(true, this, AfterFontSizeSetEvent.class, fontSizeEvent -> shieldImage.setImage(ImageService.getImage("/images/ships/icons/shield2_" + color + ".png"))));
//    }

    public void updateValues(double kinetic, double thermal, double caustic, double explosive, double plasma, double absolute, double antiXeno) {
//        this.raw = raw;
        this.kinetic = kinetic;
        this.thermal = thermal;
        this.caustic = caustic;
        this.explosive = explosive;
        this.plasma = plasma;
        this.absolute = absolute;
        this.antiXeno = antiXeno;
        update();
    }

    public void update() {
//        if (!this.color.equals("blue")) {
//            rawLabel.setText(Formatters.NUMBER_FORMAT_2_NO_GROUP.format(raw));
//        }
        kineticLabel.setText(Formatters.NUMBER_FORMAT_2_NO_GROUP.format(kinetic));
        thermalLabel.setText(Formatters.NUMBER_FORMAT_2_NO_GROUP.format(thermal));
        causticLabel.setText(Formatters.NUMBER_FORMAT_2_NO_GROUP.format(caustic));
        explosiveLabel.setText(Formatters.NUMBER_FORMAT_2_NO_GROUP.format(explosive));
        plasmaLabel.setText(Formatters.NUMBER_FORMAT_2_NO_GROUP.format(plasma));
        absoluteLabel.setText(Formatters.NUMBER_FORMAT_2_NO_GROUP.format(absolute));
        antiXenoLabel.setText(Formatters.NUMBER_FORMAT_2_NO_GROUP.format(antiXeno));
    }
}
