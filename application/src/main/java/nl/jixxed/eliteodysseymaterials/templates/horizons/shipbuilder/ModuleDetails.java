/*
 * Copyright (c) 2026 Jixxed
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package nl.jixxed.eliteodysseymaterials.templates.horizons.shipbuilder;

import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.domain.ships.HardpointModule;
import nl.edomh.core.domain.ships.MiningHardpointModule;
import nl.edomh.core.domain.ships.ShipModule;
import nl.edomh.core.domain.ships.utility.PointDefence;
import nl.edomh.core.enums.ModuleAttribute;
import nl.edomh.core.enums.NotificationType;
import nl.edomh.core.helper.Formatters;
import nl.edomh.core.service.LocaleService;
import nl.edomh.core.service.event.EventService;
import nl.edomh.core.service.ships.LegacyModuleService;
import nl.edomh.ui.shared.builder.BoxBuilder;
import nl.edomh.ui.shared.builder.FlowPaneBuilder;
import nl.edomh.ui.shared.builder.LabelBuilder;
import nl.edomh.ui.shared.service.NotificationService;
import nl.edomh.ui.shared.templates.components.GrowingRegion;
import nl.edomh.ui.shared.templates.destroyables.DestroyableEventTemplate;
import nl.edomh.ui.shared.templates.destroyables.DestroyableFlowPane;
import nl.edomh.ui.shared.templates.destroyables.DestroyableLabel;
import nl.edomh.ui.shared.templates.destroyables.DestroyableVBox;
import nl.jixxed.eliteodysseymaterials.service.event.LegacyModuleSavedEvent;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class ModuleDetails extends DestroyableVBox implements DestroyableEventTemplate {
    private DestroyableFlowPane properties;
    private DestroyableFlowPane attributes;
    private DestroyableLabel legacySaveButton;
    private DestroyableLabel moduleName;
    private ShipModule shipModule;

    public ModuleDetails(ShipModule shipModule) {
        this.shipModule = shipModule;
        initComponents();
        initEventHandling();
    }

    @Override
    public void initComponents() {
        this.getStyleClass().add("module-details");
        legacySaveButton = LabelBuilder.builder()
                .withStyleClass("legacy-save")
                .withText("module.details.save.legacy")
                .withVisibility(false)
                .withManaged(false)
                .withOnMouseClicked(_ -> {
                    LegacyModuleService.saveLegacyModule(shipModule);
                    EventService.publish(new LegacyModuleSavedEvent());
                    NotificationService.showInformation(NotificationType.SUCCESS, LocaleService.LocaleString.of("notification.legacy.saved.title"), LocaleService.LocaleString.of("notification.legacy.saved.text"));
                })
                .build();
        moduleName = LabelBuilder.builder()
                .withStyleClass("title")
                .withNonLocalizedText("")
                .build();
        final DestroyableLabel moduleSpecs = LabelBuilder.builder()
                .withStyleClass("title")
                .withText("module.details.module.specs")
                .build();
        properties = FlowPaneBuilder.builder()
                .withStyleClass("properties")
                .build();
        attributes = FlowPaneBuilder.builder()
                .withStyleClass("attributes")
                .build();
        this.getNodes().addAll(BoxBuilder.builder().withNodes(moduleName, new GrowingRegion(), legacySaveButton).buildHBox(), properties, moduleSpecs, attributes);
        update();
    }

    @Override
    public void initEventHandling() {

    }

    private void addEngineering(String text, int index, int size) {
        properties.getNodes().add(new ModuleDetailsProperty("module.details.engineering", "notification.value.text", text, index, size));//TODO add locale value (not notification)
    }

    private void addPrice(String text, int index, int size) {
        properties.getNodes().add(new ModuleDetailsProperty(shipModule.isMerc() ? "module.details.mercprice" : "module.details.price", shipModule.isMerc() ? "module.details.mercprice.value" : "module.details.price.value", text, index, size));

    }

    private void addBuyPrice(String text, int index, int size) {
        properties.getNodes().add(new ModuleDetailsProperty("module.details.buyprice", "module.details.buyprice.value", text, index, size));
    }

    private void addRebuyPrice(String text, int index, int size) {
        properties.getNodes().add(new ModuleDetailsProperty("module.details.rebuyprice", "module.details.rebuyprice.value", text, index, size));
    }

    private void addModuleType(String text, int index, int size) {
        properties.getNodes().add(new ModuleDetailsProperty("module.details.type", "notification.value.text", text, index, size));
    }

    private void update() {
        legacySaveButton.setVisible(false);
        legacySaveButton.setManaged(false);
        final boolean modulePresent = shipModule != null;
        attributes.getNodes().clear();
        properties.getNodes().clear();
        if (modulePresent) {
            int propertyIndex = 0;
            int size = 2 + (shipModule.getModifications().isEmpty() ? 0 : 1) + (shipModule.getBuyPrice() != null ? 1 : 0);
            addPrice(Formatters.NUMBER_FORMAT_0.format(shipModule.getBasePrice()), propertyIndex++, size);
            if (shipModule.getBuyPrice() != null) {
                addBuyPrice(Formatters.NUMBER_FORMAT_0.format(shipModule.getBuyPrice()), propertyIndex++, size);
            }
            addRebuyPrice(Formatters.NUMBER_FORMAT_0.format(shipModule.isMerc() ? 0D : (shipModule.getBuyPrice() != null ? shipModule.getBuyPrice() : shipModule.getBasePrice()) * 0.05), propertyIndex++, size);
            if (!shipModule.getModifications().isEmpty()) {
                addEngineering(Stream.concat(shipModule.getModifications().stream()
                                        .map(modification -> LocaleService.getLocalizedStringForCurrentLocale(modification.getModification().getLocalizationKey())),
                                shipModule.getExperimentalEffects().stream()
                                        .map(modification -> LocaleService.getLocalizedStringForCurrentLocale(modification.getLocalizationKey())))
                        .collect(Collectors.joining(", ")), propertyIndex++, size);
            }
            moduleName.setText(LocaleService.getLocalizedStringForCurrentLocale(shipModule.getLocalizationKey()) + " " + shipModule.getModuleSize().intValue() + shipModule.getModuleClass() + ((shipModule instanceof HardpointModule hardpointModule ? "-" + hardpointModule.getMounting().getShortName() : "")));
            String type = "module.details.type.regular";
            if (shipModule.isMerc()) {
                type = "module.details.type.merc";
            } else if (shipModule.isPreEngineered()) {
                type = "module.details.type.preengineered";
            } else if (shipModule.isLegacy()) {
                type = "module.details.type.legacy";
            }
            addModuleType(LocaleService.getLocalizedStringForCurrentLocale(type), propertyIndex++, size);
            List<ModuleAttribute> attributesList = shipModule.getAttibutes().stream().filter(Predicate.not(shipModule::isHiddenStat)).collect(Collectors.toList());

            if (shipModule instanceof HardpointModule && !attributesList.contains(ModuleAttribute.DAMAGE_PER_SECOND)) {
                attributesList.add(ModuleAttribute.DAMAGE_PER_SECOND);
            }
            if (shipModule instanceof HardpointModule || shipModule instanceof MiningHardpointModule || shipModule instanceof PointDefence) {
                Stream.of(ModuleAttribute.KINETIC_DAMAGE_RATIO,
                                ModuleAttribute.THERMAL_DAMAGE_RATIO,
                                ModuleAttribute.ANTI_XENO_DAMAGE_RATIO,
                                ModuleAttribute.ABSOLUTE_DAMAGE_RATIO,
                                ModuleAttribute.EXPLOSIVE_DAMAGE_RATIO,
                                ModuleAttribute.CAUSTIC_DAMAGE_RATIO,
                                ModuleAttribute.PLASMA_DAMAGE_RATIO)
                        .forEach(attributesList::remove);
                Stream.of(ModuleAttribute.DAMAGE_ABSOLUTE,
                                ModuleAttribute.DAMAGE_THERMAL,
                                ModuleAttribute.DAMAGE_KINETIC,
                                ModuleAttribute.DAMAGE_EXPLOSIVE,
                                ModuleAttribute.DAMAGE_CAUSTIC,
                                ModuleAttribute.DAMAGE_ANTI_XENO,
                                ModuleAttribute.DAMAGE_PLASMA)
                        .forEach(horizonsModifier -> {
                            if ((Double) shipModule.getOriginalAttributeValue(horizonsModifier) == 0.0 && (Double) shipModule.getAttributeValue(horizonsModifier, 1.0, true) == 0.0) {
                                attributesList.remove(horizonsModifier);
                            }
                        });
//                attributesList.remove(ModuleAttribute.DAMAGE_TYPE);//not able to detect modifications, so we leave it out
            }

            List<ModuleAttribute> sortedAttributesList = attributesList.stream().sorted(Comparator.comparing(ModuleAttribute::getOrder)).toList();

            for (int i = 0; i < sortedAttributesList.size(); i++) {
                ModuleAttribute moduleAttribute = sortedAttributesList.get(i);
                addAttribute(moduleAttribute, shipModule, i, sortedAttributesList.size());
            }
            if (shipModule.isLegacy()) {
                legacySaveButton.setVisible(true);
                legacySaveButton.setManaged(true);
            }
        }
    }

    private void addAttribute(ModuleAttribute moduleAttribute, ShipModule shipModule, int index, int size) {
        ModuleDetailsAttribute moduleDetailsAttribute = new ModuleDetailsAttribute(moduleAttribute, shipModule, index, size);
        attributes.getNodes().add(moduleDetailsAttribute);

    }

}
