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

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.MouseEvent;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.constants.HorizonsBlueprintConstants;
import nl.edomh.core.constants.PreferenceConstants;
import nl.edomh.core.domain.*;
import nl.edomh.core.domain.ships.*;
import nl.edomh.core.domain.ships.core_internals.*;
import nl.edomh.core.enums.*;
import nl.edomh.core.service.LocaleService;
import nl.edomh.core.service.PreferencesService;
import nl.edomh.core.service.UserPreferencesService;
import nl.edomh.core.service.WishlistService;
import nl.edomh.core.service.event.EventService;
import nl.edomh.core.service.event.HorizonsWishlistBlueprintEvent;
import nl.edomh.core.service.event.ImportResultEvent;
import nl.edomh.core.service.event.ShipLoadoutEvent;
import nl.edomh.core.service.ships.ShipMapper;
import nl.edomh.core.service.ships.ShipService;
import nl.edomh.core.service.spansh.SpanshService;
import nl.edomh.ui.shared.builder.*;
import nl.edomh.ui.shared.enums.HorizonsTabType;
import nl.edomh.ui.shared.enums.MainTabType;
import nl.edomh.ui.shared.helper.ClipboardHelper;
import nl.edomh.ui.shared.service.NotificationService;
import nl.edomh.ui.shared.service.event.*;
import nl.edomh.ui.shared.templates.components.GrowingRegion;
import nl.edomh.ui.shared.templates.destroyables.*;
import nl.jixxed.eliteodysseymaterials.helper.DeeplinkHelper;
import nl.jixxed.eliteodysseymaterials.service.event.*;
import org.controlsfx.control.PopOver;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static nl.jixxed.eliteodysseymaterials.helper.DeeplinkHelper.slefConsumer;

//import nl.edomh.schemas.slef.Slef;

@Slf4j
public class ControlsSection extends DestroyableHBox implements DestroyableEventTemplate {
    private static final ApplicationState APPLICATION_STATE = ApplicationState.getInstance();
    private static final String FX_FONT_SIZE_DPX = "-fx-font-size: %dpx";

    @Getter
    private DestroyableComboBox<ShipConfiguration> shipSelect;
    private DestroyableButton quickCreate;
    private DestroyableButton quickFavourites;
    private DestroyableMenuButton menuButton;
    private DestroyableMenuButton addAllToWishlist;
    private DestroyableMenuButton addChangedToWishlist;
    private DestroyableButton plotSpansh;
    private DestroyableResizableImageView shipsHelp;

    public ControlsSection() {
        initComponents();
        initEventHandling();
    }

    private static void setArmourFavourite() {
        Ship ship = APPLICATION_STATE.getShip();
        ship.getCoreSlots().stream().filter(slot -> SlotType.CORE_ARMOUR.equals(slot.getSlotType())).findFirst().ifPresent(slot -> {
            List<ShipModule> armours = ShipModule.getModules(SlotType.CORE_ARMOUR);
            Boolean preferMkII = UserPreferencesService.getPreference("ships.favourite.armour.module.mkii", false);
            armours.stream()
                    .map(Armour.class::cast)
                    .filter(armour -> armour.getShipType().equals(ship.getShipType()))
                    .filter(armour -> armour.isAllowed(ship.getShipType()))
                    .filter(armour -> armour.getArmourType().getMainType().equals(UserPreferencesService.getPreference("ships.favourite.armour.module", ArmourMainType.LIGHTWEIGHT_ALLOY)))
                    .sorted(Comparator.comparing((Armour armour) -> armour.getArmourType().getSubType().equals((preferMkII) ? ArmourSubType.ABLATIVE : ArmourSubType.NORMAL)).reversed())
                    .findFirst().ifPresent(armour -> {
                        slot.setShipModule(armour.Clone());
                    });
            HorizonsBlueprintType blueprint = UserPreferencesService.getPreference("ships.favourite.armour.blueprint", HorizonsBlueprintType.NONE);
            if (!blueprint.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyModification(blueprint, HorizonsBlueprintGrade.GRADE_5, BigDecimal.ONE);
            } else {
                slot.getShipModule().removeModifications();
            }
            HorizonsBlueprintType effect = UserPreferencesService.getPreference("ships.favourite.armour.experimental", HorizonsBlueprintType.NONE);
            if (!effect.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyExperimentalEffect(effect);
            } else {
                slot.getShipModule().removeExperimentalEffects();
            }
        });
    }

    private static void setPowerPlantFavourite() {
        APPLICATION_STATE.getShip().getCoreSlots().stream().filter(slot -> SlotType.CORE_POWER_PLANT.equals(slot.getSlotType())).findFirst().ifPresent(slot -> {
            List<ShipModule> powerPlants = ShipModule.getModules(SlotType.CORE_POWER_PLANT);
            Boolean preferGuardian = UserPreferencesService.getPreference("ships.favourite.powerplant.guardian", false);
            ModuleClass preferedModuleClass = UserPreferencesService.getPreference("ships.favourite.powerplant.class", ModuleClass.E);
            powerPlants.stream()
                    .map(PowerPlant.class::cast)
                    .filter(module -> module.getModuleSize().intValue() == slot.getSlotSize())
                    .sorted(Comparator.comparing((PowerPlant powerPlant) -> preferGuardian == Origin.GUARDIAN.equals(powerPlant.getOrigin()))
                            .thenComparing((PowerPlant powerPlant) -> preferedModuleClass.equals(powerPlant.getModuleClass()))
                            .reversed())
                    .findFirst()
                    .ifPresent(powerPlant -> {
                        slot.setShipModule(powerPlant.Clone());
                    });
            HorizonsBlueprintType blueprint = UserPreferencesService.getPreference("ships.favourite.powerplant.blueprint", HorizonsBlueprintType.NONE);
            if (!blueprint.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyModification(blueprint, HorizonsBlueprintGrade.GRADE_5, BigDecimal.ONE);
            } else {
                slot.getShipModule().removeModifications();
            }
            HorizonsBlueprintType effect = UserPreferencesService.getPreference("ships.favourite.powerplant.experimental", HorizonsBlueprintType.NONE);
            if (!effect.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyExperimentalEffect(effect);
            } else {
                slot.getShipModule().removeExperimentalEffects();
            }

        });
    }

    private static void setThrustersFavourite() {
        Ship ship = APPLICATION_STATE.getShip();
        boolean preferMkII = UserPreferencesService.getPreference("ships.favourite.thruster.mkii", false);
        boolean preferEnhanced = UserPreferencesService.getPreference("ships.favourite.thruster.enhanced", false);
        ship.getCoreSlots().stream().filter(slot -> SlotType.CORE_THRUSTERS.equals(slot.getSlotType())).findFirst().ifPresent(slot -> {
            List<ShipModule> thrusters = ShipModule.getModules(SlotType.CORE_THRUSTERS);
            ModuleClass preferedModuleClass = UserPreferencesService.getPreference("ships.favourite.thruster.class", ModuleClass.E);
            thrusters.stream()
                    .map(Thrusters.class::cast)
                    .filter(module -> module.getModuleSize().intValue() == slot.getSlotSize())
                    .filter(module -> module.isAllowed(ship.getShipType()))
                    .sorted(Comparator.comparing((Thrusters module) -> preferMkII == (HorizonsBlueprintName.THRUSTERS_MK_II_AGILE.equals(module.getName()) || HorizonsBlueprintName.THRUSTERS_MK_II.equals(module.getName())))
                            .thenComparing((Thrusters module) -> preferEnhanced == HorizonsBlueprintName.ENHANCED_THRUSTERS.equals(module.getName()))
                            .thenComparing((Thrusters module) -> preferedModuleClass.equals(module.getModuleClass()))
                            .reversed())
                    .findFirst()
                    .ifPresent(thruster -> {
                        slot.setShipModule(thruster.Clone());
                    });
            HorizonsBlueprintType blueprint = UserPreferencesService.getPreference("ships.favourite.thruster.blueprint", HorizonsBlueprintType.NONE);
            if (!blueprint.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyModification(blueprint, HorizonsBlueprintGrade.GRADE_5, BigDecimal.ONE);
            } else {
                slot.getShipModule().removeModifications();
            }
            HorizonsBlueprintType effect = UserPreferencesService.getPreference("ships.favourite.thruster.experimental", HorizonsBlueprintType.NONE);
            if (!effect.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyExperimentalEffect(effect);
            } else {
                slot.getShipModule().removeExperimentalEffects();
            }
        });
    }

    private static void setFrameShiftDriveFavourite() {
        Ship ship = APPLICATION_STATE.getShip();
        ship.getCoreSlots().stream().filter(slot -> SlotType.CORE_FRAME_SHIFT_DRIVE.equals(slot.getSlotType())).findFirst().ifPresent(slot -> {
            boolean preferSCO = UserPreferencesService.getPreference("ships.favourite.fsd.sco", false);
            boolean preferPreEngineered = UserPreferencesService.getPreference("ships.favourite.fsd.preengineered", false);
            boolean preferMkII = UserPreferencesService.getPreference("ships.favourite.fsd.mkii", false);
            ModuleClass preferedModuleClass = UserPreferencesService.getPreference("ships.favourite.fsd.class", ModuleClass.E);

            ShipModule.getModules(SlotType.CORE_FRAME_SHIFT_DRIVE).stream()
                    .map(FrameShiftDrive.class::cast)
                    .filter(module -> !module.isCGExclusive())
                    .filter(module -> module.isAllowed(ship.getShipType()))
                    .filter(module -> module.getModuleSize().intValue() == slot.getSlotSize())
                    .sorted(Comparator.comparing((FrameShiftDrive module) -> preferMkII == module.getName().equals(HorizonsBlueprintName.FRAME_SHIFT_DRIVE_OVERCHARGE_MK_II))
                            .thenComparing((FrameShiftDrive module) -> preferPreEngineered == (module.getName().equals(HorizonsBlueprintName.FRAME_SHIFT_DRIVE_PRE) || module.getName().equals(HorizonsBlueprintName.FRAME_SHIFT_DRIVE_OVERCHARGE_PRE)))
                            .thenComparing((FrameShiftDrive module) -> preferSCO == (module.getName().equals(HorizonsBlueprintName.FRAME_SHIFT_DRIVE_OVERCHARGE) || module.getName().equals(HorizonsBlueprintName.FRAME_SHIFT_DRIVE_OVERCHARGE_PRE)))
                            .thenComparing((FrameShiftDrive module) -> preferedModuleClass.equals(module.getModuleClass()))
                            .reversed()
                    )
                    .findFirst()
                    .ifPresent(frameShiftDrive -> {
                        slot.setShipModule(frameShiftDrive.Clone());
                    });

            if (!slot.getShipModule().isPreEngineered()) {
                HorizonsBlueprintType blueprint = UserPreferencesService.getPreference("ships.favourite.fsd.blueprint", HorizonsBlueprintType.NONE);
                if (!blueprint.equals(HorizonsBlueprintType.NONE)) {
                    slot.getShipModule().applyModification(blueprint, HorizonsBlueprintGrade.GRADE_5, BigDecimal.ONE);
                } else {
                    slot.getShipModule().removeModifications();
                }
            }
            HorizonsBlueprintType effect = UserPreferencesService.getPreference("ships.favourite.fsd.experimental", HorizonsBlueprintType.NONE);
            if (!effect.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyExperimentalEffect(effect);
            } else {
                slot.getShipModule().removeExperimentalEffects();
            }
        });
    }

    private static void setLifeSupportFavourite() {
        APPLICATION_STATE.getShip().getCoreSlots().stream().filter(slot -> SlotType.CORE_LIFE_SUPPORT.equals(slot.getSlotType())).findFirst().ifPresent(slot -> {
            ModuleClass preferedModuleClass = UserPreferencesService.getPreference("ships.favourite.lifesupport.class", ModuleClass.E);
            List<ShipModule> lifesupports = ShipModule.getModules(SlotType.CORE_LIFE_SUPPORT);
            lifesupports.stream()
                    .map(LifeSupport.class::cast)
                    .filter(module -> module.getModuleSize().intValue() == slot.getSlotSize())
                    .sorted(Comparator.comparing((LifeSupport module) -> preferedModuleClass.equals(module.getModuleClass()))
                            .reversed())
                    .findFirst()
                    .ifPresent(lifesupport -> {
                        slot.setShipModule(lifesupport.Clone());
                    });
            HorizonsBlueprintType blueprint = UserPreferencesService.getPreference("ships.favourite.lifesupport.blueprint", HorizonsBlueprintType.NONE);
            if (!blueprint.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyModification(blueprint, HorizonsBlueprintGrade.GRADE_5, BigDecimal.ONE);
            } else {
                slot.getShipModule().removeModifications();
            }
        });
    }

    private static void setPowerDistributorFavourite() {
        APPLICATION_STATE.getShip().getCoreSlots().stream().filter(slot -> SlotType.CORE_POWER_DISTRIBUTION.equals(slot.getSlotType())).findFirst().ifPresent(slot -> {
            Boolean preferGuardian = UserPreferencesService.getPreference("ships.favourite.powerdistributor.guardian", false);
            ModuleClass preferedModuleClass = UserPreferencesService.getPreference("ships.favourite.powerdistributor.class", ModuleClass.E);
            List<ShipModule> powerDistributors = ShipModule.getModules(SlotType.CORE_POWER_DISTRIBUTION);
            powerDistributors.stream()
                    .map(PowerDistributor.class::cast)
                    .filter(module -> module.getModuleSize().intValue() == slot.getSlotSize())
                    .sorted(Comparator.comparing((PowerDistributor powerPlant) -> preferGuardian == Origin.GUARDIAN.equals(powerPlant.getOrigin()))
                            .thenComparing((PowerDistributor powerPlant) -> preferedModuleClass.equals(powerPlant.getModuleClass()))
                            .reversed())
                    .findFirst()
                    .ifPresent(powerDistributor -> {
                        slot.setShipModule(powerDistributor.Clone());
                    });

            HorizonsBlueprintType blueprint = UserPreferencesService.getPreference("ships.favourite.powerdistributor.blueprint", HorizonsBlueprintType.NONE);
            if (!blueprint.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyModification(blueprint, HorizonsBlueprintGrade.GRADE_5, BigDecimal.ONE);
            } else {
                slot.getShipModule().removeModifications();
            }
            HorizonsBlueprintType effect = UserPreferencesService.getPreference("ships.favourite.powerdistributor.experimental", HorizonsBlueprintType.NONE);
            if (!effect.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyExperimentalEffect(effect);
            } else {
                slot.getShipModule().removeExperimentalEffects();
            }

        });
    }

    private static void setSensorFavourite() {
        APPLICATION_STATE.getShip().getCoreSlots().stream().filter(slot -> SlotType.CORE_SENSORS.equals(slot.getSlotType())).findFirst().ifPresent(slot -> {
            ModuleClass preferedModuleClass = UserPreferencesService.getPreference("ships.favourite.sensors.class", ModuleClass.E);
            List<ShipModule> sensors = ShipModule.getModules(SlotType.CORE_SENSORS);
            sensors.stream()
                    .map(Sensors.class::cast)
                    .filter(module -> module.getModuleSize().intValue() == slot.getSlotSize())
                    .sorted(Comparator.comparing((Sensors module) -> preferedModuleClass.equals(module.getModuleClass()))
                            .reversed())
                    .findFirst()
                    .ifPresent(sensor -> {
                        slot.setShipModule(sensor.Clone());
                    });
            HorizonsBlueprintType blueprint = UserPreferencesService.getPreference("ships.favourite.sensors.blueprint", HorizonsBlueprintType.NONE);
            if (!blueprint.equals(HorizonsBlueprintType.NONE)) {
                slot.getShipModule().applyModification(blueprint, HorizonsBlueprintGrade.GRADE_5, BigDecimal.ONE);
            } else {
                slot.getShipModule().removeModifications();
            }
        });
    }

    private static DestroyableHBox getHint(String hint) {
        return BoxBuilder.builder()
                .withStyleClass("hint-line")
                .withNodes(
                        LabelBuilder.builder()
                                .withStyleClass("hint-color")
                                .withText("tab.ships." + hint + ".hint")
                                .build(),
                        LabelBuilder.builder()
                                .withStyleClass("ship-text")
                                .withText("tab.ships." + hint + ".hint.explain")
                                .build()
                ).buildHBox();
    }

    private static List<HorizonsWishlistBlueprint> getExperimentalEffectBlueprints(
            boolean all, ShipConfigurationSlot slot, HorizonsBlueprintName name) {
        return slot.getExperimentalEffect().stream()
                .map(effect -> {
                    if (all || didNotHaveModule(slot) || hasDifferentExperimentalEffect(slot, effect) || hasDifferentModification(slot)) {
                        final HorizonsWishlistBlueprint bp = new HorizonsExperimentalWishlistBlueprint(effect.getType());
                        bp.setRecipeName(name);
                        bp.setVisible(true);
                        return bp;
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .toList();
    }

    private static boolean hasDifferentModification(ShipConfigurationSlot slot) {
//        return slot.getOldModule().getModification().stream()
//                .noneMatch(oldMod -> slot.getModification().stream()
//                        .anyMatch(modification -> oldMod.getType().equals(modification.getType())));
        return hasDifferentModification(slot, slot.getFirstModification());
    }

    private static boolean hasDifferentModification(ShipConfigurationSlot slot, ShipConfigurationModification
            modification) {
        ShipConfigurationOldModule oldModule = slot.getOldModule();
        ShipConfigurationModification oldModification = oldModule != null ? oldModule.getFirstModification() : null;

        if (modification == null || oldModification == null) {
            return modification != oldModification; // true if one is null, false if both are null
        }
        return !oldModification.getType().equals(modification.getType());
    }

    private static boolean hasDifferentExperimentalEffect(ShipConfigurationSlot slot) {
//        return slot.getOldModule().getExperimentalEffect().stream()
//                .noneMatch(oldEffect -> oldEffect.getType().equals(effect.getType()));
        return hasDifferentExperimentalEffect(slot, slot.getFirstExperimentalEffect());
    }

    private static boolean hasDifferentSynthesis(ShipConfigurationSlot slot) {
        ShipConfigurationOldModule oldModule = slot.getOldModule();
        HorizonsBlueprintGrade oldSynthesis = oldModule != null ? oldModule.getSynthesis() : null;
        return !Objects.equals(slot.getSynthesis(), oldSynthesis);
    }

    private static boolean hasDifferentExperimentalEffect(ShipConfigurationSlot
                                                                  slot, ShipConfigurationExperimentalEffect effect) {
        ShipConfigurationOldModule oldModule = slot.getOldModule();
        ShipConfigurationExperimentalEffect oldEffect = oldModule != null ? oldModule.getFirstExperimentalEffect() : null;

        if (effect == null || oldEffect == null) {
            return effect != oldEffect; // true if one is null, false if both are null
        }
        return !oldEffect.getType().equals(effect.getType());
    }

    private static List<HorizonsWishlistBlueprint> getModuleBlueprints(boolean all, ShipConfigurationSlot
            slot, HorizonsBlueprintName name) {
        final List<HorizonsWishlistBlueprint> wishlistBlueprints = new ArrayList<>();
        slot.getModification().forEach(modification -> {
            ShipModule module = ShipModule.getModule(slot.getId());
            if (module.isPreEngineered()) {
                if (all || didNotHaveModule(slot) || hasDifferentModification(slot)) {
                    if (module.hasTechBrokerBlueprint()) {
                        final HorizonsTechBrokerWishlistBlueprint bp = new HorizonsTechBrokerWishlistBlueprint(module.techBrokerBlueprint().getHorizonsBlueprintType());
                        bp.setRecipeName(module.techBrokerBlueprint().getHorizonsBlueprintName());
                        bp.setVisible(true);
                        wishlistBlueprints.add(bp);
                    }
                }
                //effect
                HorizonsBlueprintType effect = null;
                if (all || didNotHaveModule(slot) || hasDifferentExperimentalEffect(slot) || hasDifferentModification(slot)) {
                    effect = slot.getFirstExperimentalEffect() != null ? slot.getFirstExperimentalEffect().getType() : null;
                }

                if (effect != null) {
                    final HorizonsExperimentalWishlistBlueprint bp = new HorizonsExperimentalWishlistBlueprint(effect);
                    bp.setVisible(true);
                    bp.setRecipeName(name);
                    wishlistBlueprints.add(bp);
                }
            } else {
                //get grade
                final HorizonsBlueprintGrade grade = modification.getGrade();
                //get grades before and including grade
                final Map<HorizonsBlueprintGrade, Double> gradePercentageToComplete = new EnumMap<>(HorizonsBlueprintGrade.class);
                if (all || didNotHaveModule(slot) || hasDifferentModification(slot, modification)) {
                    if (isMercModule(slot)) {
                        HorizonsBlueprintConstants.getOutfittingBlueprints().entrySet().stream()
                                .filter(entry -> entry.getValue().getModuleID().equals(slot.getId()))
                                .findFirst()
                                .map(Map.Entry::getKey)
                                .ifPresent(bpName -> {
                                    final HorizonsOutfittingWishlistBlueprint bp = new HorizonsOutfittingWishlistBlueprint();
                                    bp.setRecipeName(bpName);
                                    wishlistBlueprints.add(bp);
                                });
                    }
                    gradePercentageToComplete.putAll(getPercentagesUpTo(modification, name, grade));
                } else {
                    final ShipConfigurationModification oldModification = slot.getOldModule().getModification().stream().filter(oldMod -> oldMod.getType().equals(modification.getType())).findFirst().orElseThrow(IllegalArgumentException::new);
                    final HorizonsBlueprintGrade oldGrade = oldModification.getGrade();
                    if (hasHigherGrade(oldGrade, grade) || (hasSameGrade(oldGrade, grade) && hasHigherCompletion(modification, oldModification))) {
                        gradePercentageToComplete.putAll(getPercentagesToComplete(name, modification, oldGrade, grade, oldModification));
                    } else {
                        gradePercentageToComplete.putAll(getPercentagesUpTo(modification, name, grade));
                    }

                    //cases
                    //oldgrade is lower -> upgrade from oldgrade to new grade
                    //no oldmodule or oldgrade is higher -> upgrade from 0 to new grade
                }

                //effect
                HorizonsBlueprintType effect = null;
                if(!modification.getType().isMercOnly()) {
                    if (all || didNotHaveModule(slot) || hasDifferentExperimentalEffect(slot) || hasDifferentModification(slot)) {
                        effect = slot.getFirstExperimentalEffect() != null ? slot.getFirstExperimentalEffect().getType() : null;
                    }
                }

                    if (!gradePercentageToComplete.values().stream().allMatch(rolls -> rolls.equals(0D))) {
                        final HorizonsModuleWishlistBlueprint bp = new HorizonsModuleWishlistBlueprint(modification.getType(), gradePercentageToComplete);
                        bp.setExperimentalEffect(effect);
                        bp.setRecipeName(name);
                        bp.setVisible(true);
                        wishlistBlueprints.add(bp);
                    } else if (effect != null) {
                        final HorizonsExperimentalWishlistBlueprint bp = new HorizonsExperimentalWishlistBlueprint(effect);
                        bp.setVisible(true);
                        bp.setRecipeName(name);
                        wishlistBlueprints.add(bp);
                    }
            }
        });
        if (!HorizonsBlueprintGrade.NONE.equals(slot.getSynthesis())) {
            if (all || hasDifferentSynthesis(slot)) {
                HorizonsSynthesisWishlistBlueprint synthesisWishlistBlueprint = new HorizonsSynthesisWishlistBlueprint(slot.getSynthesis());
                ShipModule.getModule(slot.getId()).synthesisBlueprints().stream()
                        .filter(synthesis -> synthesis.getHorizonsBlueprintGrade().equals(slot.getSynthesis()))
                        .findFirst()
                        .ifPresent(blueprint -> {
                            synthesisWishlistBlueprint.setRecipeName(blueprint.getBlueprintName());
                            wishlistBlueprints.add(synthesisWishlistBlueprint);
                        });
            }

        }
        return wishlistBlueprints;
    }

    private static boolean isMercModule(ShipConfigurationSlot slot) {
        return ShipModule.getModule(slot.getId()).isMerc();
    }

    private static Map<HorizonsBlueprintGrade, Double> getPercentagesToComplete(HorizonsBlueprintName
                                                                                        name, ShipConfigurationModification modification, HorizonsBlueprintGrade oldGrade, HorizonsBlueprintGrade
                                                                                        grade, ShipConfigurationModification oldModification) {
        return HorizonsBlueprintConstants.getEngineerableBlueprintGrades(name, modification.getType())
                .stream()
                .filter(gradeToAdd -> gradeToAdd.getGrade() >= oldGrade.getGrade() && gradeToAdd.getGrade() <= grade.getGrade())
                .map(horizonsBlueprintGrade -> {
                    double percentageToComplete = getPercentageToComplete(modification, horizonsBlueprintGrade, oldGrade, grade, oldModification);
                    if (percentageToComplete > 0D) {
                        return Map.entry(horizonsBlueprintGrade, percentageToComplete);
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private static double getPercentageToComplete(ShipConfigurationModification
                                                          modification, HorizonsBlueprintGrade horizonsBlueprintGrade, HorizonsBlueprintGrade
                                                          oldGrade, HorizonsBlueprintGrade grade, ShipConfigurationModification oldModification) {
        double percentageToComplete;
        if (horizonsBlueprintGrade.equals(oldGrade) && horizonsBlueprintGrade.equals(grade)) {
            percentageToComplete = modification.getPercentComplete().doubleValue() - oldModification.getPercentComplete().doubleValue();
        } else if (horizonsBlueprintGrade.equals(grade)) {
            percentageToComplete = modification.getPercentComplete().doubleValue();
        } else if (horizonsBlueprintGrade.equals(oldGrade)) {
            percentageToComplete = 1D - oldModification.getPercentComplete().doubleValue();
        } else {
            percentageToComplete = 1D;
        }
        return percentageToComplete;
    }

    private static boolean hasHigherCompletion(ShipConfigurationModification
                                                       modification, ShipConfigurationModification oldModification) {
        return oldModification.getPercentComplete().doubleValue() <= modification.getPercentComplete().doubleValue();
    }

    private static boolean hasSameGrade(HorizonsBlueprintGrade oldGrade, HorizonsBlueprintGrade grade) {
        return oldGrade.getGrade() == grade.getGrade();
    }

    private static boolean hasHigherGrade(HorizonsBlueprintGrade oldGrade, HorizonsBlueprintGrade grade) {
        return oldGrade.getGrade() < grade.getGrade();
    }

    private static boolean didNotHaveModule(ShipConfigurationSlot slot) {
        return slot.getOldModule() == null;
    }

    @SuppressWarnings("java:S1640")
    private static Map<HorizonsBlueprintGrade, Double> getPercentagesUpTo(ShipConfigurationModification
                                                                                  modification, HorizonsBlueprintName name, HorizonsBlueprintGrade grade) {
        final Map<HorizonsBlueprintGrade, Double> gradePercentageToComplete = new HashMap<>();

        final Set<HorizonsBlueprintGrade> blueprintGrades = HorizonsBlueprintConstants.getEngineerableBlueprintGrades(name, modification.getType())
                .stream()
                .filter(gradeToAdd -> gradeToAdd.getGrade() <= grade.getGrade())
                .collect(Collectors.toSet());

        //reduce number of rolls based on percentage for final grade
        blueprintGrades.forEach(horizonsBlueprintGrade -> {
            final double percentageToComplete = (horizonsBlueprintGrade.equals(grade)) ? modification.getPercentComplete().doubleValue() : 1D;
            gradePercentageToComplete.put(horizonsBlueprintGrade, percentageToComplete);
        });
        return gradePercentageToComplete;
    }

    @Override
    public void initComponents() {
//        this.getStyleClass().add("controls");
        this.getStyleClass().add("ships-menu");
        final Set<ShipConfiguration> items = APPLICATION_STATE.getPreferredCommander()
                .map(commander -> ShipService.getShipConfigurations(commander).getAllShipConfigurations())
                .orElse(Collections.emptySet());
        this.shipSelect = ComboBoxBuilder.builder(ShipConfiguration.class)
                .withStyleClass("ship-select")
                .withFocusTraversable(false)
                .withItemsProperty(FXCollections.observableArrayList(items.stream().sorted(Comparator.comparing(ShipConfiguration::getName)).toList()))
                .withValueChangeListener((_, _, newValue) -> {
                    if (newValue != null) {
                        selectShipConfiguration(newValue);
                    }
                })
                .build();

        APPLICATION_STATE.getPreferredCommander()
                .flatMap(commander -> ShipService.getShipConfigurations(commander).getSelectedShipConfiguration())
                .ifPresent(shipConfiguration -> this.shipSelect.getSelectionModel().select(shipConfiguration));
        this.quickCreate = ButtonBuilder.builder()
                .withText("tab.ships.quick.create")
                .withOnAction(_ -> ApplicationState.getInstance().getPreferredCommander().ifPresent(commander -> {
                    final ShipConfigurations shipConfigurations = ShipService.getShipConfigurations(commander);
                    shipConfigurations.createShipConfiguration("");
                    ShipService.saveShipConfigurations(commander, shipConfigurations);
                    refreshShipSelect();
                }))
                .build();
        this.menuButton = MenuButtonBuilder.builder()
                .withText("tab.ships.options")
                .withMenuItems(
                        Map.of("tab.ships.clone", getCloneHandler(),
                                "tab.ships.create", getCreateHandler(),
                                "tab.ships.rename", getRenameHandler(),
                                "tab.ships.delete", getDeleteHandler(),
                                "tab.ships.reset", getResetHandler(),
                                "tab.ships.copy", getCopyHandler(),
                                "tab.ships.paste", getPasteHandler(),
                                "tab.ships.import", getImportHandler()
                        ),
                        Map.of(
                                "tab.ships.clone", Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() == null || this.shipSelect.getSelectionModel().getSelectedItem().getShipType() == null, this.shipSelect.getSelectionModel().selectedItemProperty()),
                                "tab.ships.rename", this.shipSelect.getSelectionModel().selectedItemProperty().isEqualTo(ShipConfiguration.CURRENT),
                                "tab.ships.copy", this.shipSelect.getSelectionModel().selectedItemProperty().isEqualTo(ShipConfiguration.CURRENT).or(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() == null || this.shipSelect.getSelectionModel().getSelectedItem().getShipType() == null, this.shipSelect.getSelectionModel().selectedItemProperty())),
                                "tab.ships.delete", this.shipSelect.getSelectionModel().selectedItemProperty().isEqualTo(ShipConfiguration.CURRENT),
                                "tab.ships.reset", this.shipSelect.getSelectionModel().selectedItemProperty().isEqualTo(ShipConfiguration.CURRENT).or(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() == null || this.shipSelect.getSelectionModel().getSelectedItem().getShipType() == null, this.shipSelect.getSelectionModel().selectedItemProperty()))
                        ),
                        Map.of(
                                "tab.ships.create", new KeyCodeCombination(KeyCode.N, KeyCodeCombination.CONTROL_DOWN),
                                "tab.ships.rename", new KeyCodeCombination(KeyCode.F2),
                                "tab.ships.delete", new KeyCodeCombination(KeyCode.DELETE),
                                "tab.ships.copy", new KeyCodeCombination(KeyCode.C, KeyCodeCombination.CONTROL_DOWN),
                                "tab.ships.clone", new KeyCodeCombination(KeyCode.D, KeyCodeCombination.CONTROL_DOWN),
                                "tab.ships.reset", new KeyCodeCombination(KeyCode.R, KeyCodeCombination.CONTROL_DOWN),
                                "tab.ships.paste", new KeyCodeCombination(KeyCode.V, KeyCodeCombination.CONTROL_DOWN)
                        ))
                .build();
        this.menuButton.setFocusTraversable(false);

        this.quickFavourites = ButtonBuilder.builder()
                .withText("tab.ships.quick.favourites")
                .withOnAction(_ -> {
                    if (APPLICATION_STATE.getShip() != null) {
                        APPLICATION_STATE.getPreferredCommander().ifPresent(commander -> {
                            final ShipConfigurations shipConfigurations = ShipService.getShipConfigurations(commander);
                            final Optional<ShipConfiguration> selectedShipConfiguration = shipConfigurations.getSelectedShipConfiguration();
                            selectedShipConfiguration.ifPresent(shipConfiguration -> {
                                setArmourFavourite();
                                setPowerPlantFavourite();
                                setThrustersFavourite();
                                setFrameShiftDriveFavourite();
                                setLifeSupportFavourite();
                                setPowerDistributorFavourite();
                                setSensorFavourite();
                                ShipMapper.toShipConfiguration(APPLICATION_STATE.getShip(), shipConfiguration, shipConfiguration.getName());
                                ShipService.saveShipConfigurations(commander, shipConfigurations);
                                EventService.publish(new HorizonsShipSelectedEvent(shipConfiguration.getUuid()));
                            });
                        });
                    }
                })
                .withDisableProperty(this.shipSelect.getSelectionModel().selectedItemProperty().isEqualTo(ShipConfiguration.CURRENT).or(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() != null && this.shipSelect.getSelectionModel().getSelectedItem().getCurrentVariant() != null, this.shipSelect.getSelectionModel().selectedItemProperty())))
                .build();
        final Integer fontSize = FontSize.valueOf(PreferencesService.getPreference(PreferenceConstants.TEXTSIZE, "NORMAL")).getSize();
        applyFontSizingHack(fontSize);

        this.addAllToWishlist = MenuButtonBuilder.builder()
                .withText("ship.blueprint.add.all.to.wishlist")
                .withDisableProperty(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() != null && this.shipSelect.getSelectionModel().getSelectedItem().getCurrentVariant() != null, this.shipSelect.getSelectionModel().selectedItemProperty()))
                .withVisibilityProperty(this.shipSelect.getSelectionModel().selectedItemProperty().map(s -> s.getShipType() != null))
                .withFocusTraversable(false)
                .build();

        this.addChangedToWishlist = MenuButtonBuilder.builder()
                .withText("ship.blueprint.add.changed.to.wishlist")
                .withDisableProperty(this.shipSelect.getSelectionModel().selectedItemProperty().isEqualTo(ShipConfiguration.CURRENT).or(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() != null && this.shipSelect.getSelectionModel().getSelectedItem().getCurrentVariant() != null, this.shipSelect.getSelectionModel().selectedItemProperty())))
                .withVisibilityProperty(this.shipSelect.getSelectionModel().selectedItemProperty().map(s -> s.getShipType() != null))
                .withFocusTraversable(false)
                .build();

        this.shipsHelp = ResizableImageViewBuilder.builder()
                .withStyleClasses("help-image")
                .withImage("nl/edomh/ui/shared/images/other/help.png")
                .withOnMouseClicked(this::showHelp)
                .withVisibilityProperty(this.shipSelect.getSelectionModel().selectedItemProperty().map(s -> s.getShipType() != null))
                .build();

        this.plotSpansh = ButtonBuilder.builder()
                .withText("tab.ships.plot")
                .withDisableProperty(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() == null || this.shipSelect.getSelectionModel().getSelectedItem().getShipType() == null, this.shipSelect.getSelectionModel().selectedItemProperty()).or(SpanshService.isWorking()).or(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() != null && this.shipSelect.getSelectionModel().getSelectedItem().getCurrentVariant() != null, this.shipSelect.getSelectionModel().selectedItemProperty())))
                .withVisibilityProperty(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() != null && this.shipSelect.getSelectionModel().getSelectedItem().getShipType() != null, this.shipSelect.getSelectionModel().selectedItemProperty()).or(SpanshService.isWorking()))
                .withOnAction(_ -> {
                    final ShipConfiguration shipConfiguration = this.shipSelect.getSelectionModel().getSelectedItem();
                    SpanshService.openPlotter(shipConfiguration);
                })
                .build();

        this.getNodes().addAll(this.shipSelect, this.quickCreate, this.menuButton, this.quickFavourites, this.addAllToWishlist, this.addChangedToWishlist, this.plotSpansh, this.shipsHelp);
        APPLICATION_STATE.getPreferredCommander().ifPresent(this::loadCommanderWishlists);
    }

    private void selectShipConfiguration(ShipConfiguration newValue) {
        APPLICATION_STATE.getPreferredCommander().ifPresent(commander -> {
            ShipService.selectShipConfiguration(this.shipSelect.getSelectionModel().getSelectedItem().getUuid(), commander);
            EventService.publish(new HorizonsShipSelectedEvent(this.shipSelect.getSelectionModel().getSelectedItem().getUuid()));
        });
    }

    private void showHelp(MouseEvent event) {
        DestroyableHBox dragDropHint = getHint("dragdrop");
        DestroyableHBox lockModeHint = getHint("lockmode");
        DestroyableHBox legacyHint = getHint("legacy");
        DestroyableHBox liveModeHint = getHint("livemode");
        DestroyableHBox textcolorHint = getHint("textcolor");
        final DestroyableVBox contentNode = BoxBuilder.builder()
                .withStyleClass("help-popover")
                .withNodes(dragDropHint, lockModeHint, legacyHint, liveModeHint, textcolorHint)
                .buildVBox();
        final DestroyablePopOver popOver = PopOverBuilder.builder()
                .withStyleClass("horizons-shipbuilder-help-popover")
                .withContent(contentNode)
                .withDetachable(false)
                .withHeaderAlwaysVisible(false)
                .withCornerRadius(0)
                .withArrowLocation(PopOver.ArrowLocation.TOP_RIGHT)
                .build();
        popOver.show(this.shipsHelp, event.getScreenX(), event.getScreenY());
    }

    private EventHandler<ActionEvent> getCopyHandler() {
        return _ -> {
            copyShipToClipboard();
            NotificationService.showInformation(NotificationType.COPY, LocaleService.LocaleString.of("notification.clipboard.title"), LocaleService.LocaleString.of("notification.clipboard.ship.copied.text"));
        };
    }
    private EventHandler<ActionEvent> getPasteHandler() {
        return _ -> {
            DeeplinkHelper.importFromClipboard();
        };
    }
    private EventHandler<ActionEvent> getImportHandler() {
        return _ -> {
            final String clipboard = Clipboard.getSystemClipboard().getString();
            if (clipboard != null && !clipboard.startsWith("edomh://")) {
                slefConsumer.accept(clipboard);
            }
        };
    }

    private EventHandler<ActionEvent> getResetHandler() {
        return _ -> {
            final Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle(LocaleService.getLocalizedStringForCurrentLocale("tab.ships.reset.confirm.title"));
            alert.setHeaderText(LocaleService.getLocalizedStringForCurrentLocale("tab.ships.reset.confirm.header"));
            alert.setContentText(LocaleService.getLocalizedStringForCurrentLocale("tab.ships.reset.confirm.content"));

            final Optional<ButtonType> result = alert.showAndWait();
            result.ifPresent(buttonType -> {
                if (buttonType == ButtonType.OK) {
                    APPLICATION_STATE.getPreferredCommander().ifPresent(commander -> {
                        final ShipConfigurations shipConfigurations = ShipService.getShipConfigurations(commander);
                        shipConfigurations.resetShipConfiguration(this.shipSelect.getSelectionModel().getSelectedItem().getUuid());
                        ShipService.saveShipConfigurations(commander, shipConfigurations);
                        EventService.publish(new HorizonsShipChoiceEvent(this.shipSelect.getSelectionModel().getSelectedItem().getUuid()));
                        refreshShipSelect();
                    });
                }
            });
        };
    }

    private EventHandler<ActionEvent> getDeleteHandler() {
        return _ -> {
            final Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle(LocaleService.getLocalizedStringForCurrentLocale("tab.ships.delete.confirm.title"));
            alert.setHeaderText(LocaleService.getLocalizedStringForCurrentLocale("tab.ships.delete.confirm.header"));
            alert.setContentText(LocaleService.getLocalizedStringForCurrentLocale("tab.ships.delete.confirm.content"));

            final Optional<ButtonType> result = alert.showAndWait();
            result.ifPresent(buttonType -> {
                if (buttonType == ButtonType.OK) {
                    APPLICATION_STATE.getPreferredCommander().ifPresent(commander -> {
                        ShipService.deleteShipConfiguration(this.shipSelect.getSelectionModel().getSelectedItem().getUuid(), commander);
                        Platform.runLater(() -> refreshShipSelect(true));
                    });
                }
            });
        };
    }

    private EventHandler<ActionEvent> getRenameHandler() {
        return _ -> showInputPopOver("tab.ships.rename", "tab.ships.rename.prompt",
                (commander, input) -> {
                    final ShipConfigurations shipConfigurations = ShipService.getShipConfigurations(commander);
                    shipConfigurations.renameShipConfiguration(this.shipSelect.getSelectionModel().getSelectedItem().getUuid(), input);
                    ShipService.saveShipConfigurations(commander, shipConfigurations);
                });
    }

    private EventHandler<ActionEvent> getCreateHandler() {
        return _ -> showInputPopOver("tab.ships.create", "tab.ships.create.prompt",
                (commander, input) -> {
                    final ShipConfigurations shipConfigurations = ShipService.getShipConfigurations(commander);
                    shipConfigurations.createShipConfiguration(input);
                    ShipService.saveShipConfigurations(commander, shipConfigurations);
                });
    }

    private void showInputPopOver(String buttonLocaleKey, String
            textfieldPromptLocaleKey, BiConsumer<Commander, String> inputHandler) {
        final DestroyableTextField textField = TextFieldBuilder.builder()
                .withStyleClasses("root", "ships-newname")
                .withNonLocalizedText(this.shipSelect.getSelectionModel().getSelectedItem().getName())
                .withPromptTextProperty(LocaleService.getStringBinding(textfieldPromptLocaleKey))
                .build();

        final DestroyableButton button = ButtonBuilder.builder()
                .withText(buttonLocaleKey)
                .build();
        final DestroyableHBox popOverContent = BoxBuilder.builder()
                .withNodes(textField, button).buildHBox();
        final DestroyablePopOver popOver = PopOverBuilder.builder()
                .withStyleClass("popover-menubutton-layout")
                .withContent(BoxBuilder.builder()
                        .withStyleClass("popover-menubutton-box")
                        .withNodes(new GrowingRegion(), popOverContent, new GrowingRegion()).buildVBox())
                .withDetachable(false)
                .withHeaderAlwaysVisible(false)
                .withCornerRadius(0)
                .withArrowLocation(PopOver.ArrowLocation.RIGHT_CENTER)
                .build();
        popOver.show(this.menuButton);
        textField.selectAll();
        button.setOnAction(_ -> APPLICATION_STATE.getPreferredCommander().ifPresent(commander -> {
            inputHandler.accept(commander, textField.getText());
            textField.clear();
            refreshShipSelect();
            popOver.hide();
        }));
        textField.setOnKeyPressed(keyEvent -> {
            if (keyEvent.getCode().equals(KeyCode.ENTER)) {
                button.fire();
            }
        });
    }

    private EventHandler<ActionEvent> getCloneHandler() {
        return _ ->
                APPLICATION_STATE.getPreferredCommander().ifPresent(commander -> {
                    final ShipConfigurations shipConfigurations = ShipService.getShipConfigurations(commander);
                    final ShipConfiguration shipConfiguration = this.shipSelect.getSelectionModel().getSelectedItem().cloneShipConfiguration();
                    shipConfigurations.addShipConfiguration(shipConfiguration);
                    shipConfigurations.setSelectedShipConfigurationUUID(shipConfiguration.getUuid());
                    ShipService.saveShipConfigurations(commander, shipConfigurations);
                    refreshShipSelect();
                });
    }

    @Override
    public void initEventHandling() {
        register(EventService.addListener(true, this, HorizonsWishlistSelectedEvent.class, _ ->
                APPLICATION_STATE.getPreferredCommander().ifPresent(this::loadCommanderWishlists)));
        register(EventService.addListener(true, this, AfterFontSizeSetEvent.class,
                fontSizeEvent -> applyFontSizingHack(fontSizeEvent.getFontSize())));
        register(EventService.addListener(true, this, 9, ShipLoadoutEvent.class, _ -> {
            refreshShipSelect();
            EventService.publish(new HorizonsShipSelectedEvent(this.shipSelect.getSelectionModel().getSelectedItem().getUuid()));
        }));
//        register(EventService.addListener(true, this, HorizonsShipChangedEvent.class, horizonsShipChangedEvent ->
//                this.activeShipUUID = horizonsShipChangedEvent.getShipUUID()));

        register(EventService.addListener(true, this, 0, HorizonsShipSelectedEvent.class, _ -> {
            APPLICATION_STATE.getPreferredCommander()
                    .flatMap(commander -> ShipService.getShipConfigurations(commander).getSelectedShipConfiguration())
                    .ifPresent(configuration -> APPLICATION_STATE.setShip(ShipMapper.toShip(configuration)));
            EventService.publish(new HorizonsShipChangedEvent(this.shipSelect.getSelectionModel().getSelectedItem().getUuid()));

        }));
        register(EventService.addListener(true, this, 0, HorizonsShipChoiceEvent.class, _ -> {
            APPLICATION_STATE.getPreferredCommander()
                    .flatMap(commander -> ShipService.getShipConfigurations(commander).getSelectedShipConfiguration())
                    .ifPresent(configuration -> APPLICATION_STATE.setShip(ShipMapper.toShip(configuration)));
            refreshShipSelect();
            EventService.publish(new HorizonsShipChangedEvent(this.shipSelect.getSelectionModel().getSelectedItem().getUuid()));

        }));

        register(EventService.addListener(true, this, ImportResultEvent.class, importResultEvent -> {
            if (importResultEvent.getResult().getResultType().equals(ImportResult.ResultType.SUCCESS_HORIZONS_SHIP)
                    || importResultEvent.getResult().getResultType().equals(ImportResult.ResultType.SUCCESS_SLEF)) {
                refreshShipSelect();
                EventService.publish(new HorizonsShipChangedEvent(this.shipSelect.getSelectionModel().getSelectedItem().getUuid()));
            }
        }));

        register(EventService.addListener(true, this, DeleteSelectedItemEvent.class, event -> {
            if (event.getSelectedTab() == MainTabType.HORIZONS && event.getSelectedChildTab() == HorizonsTabType.SHIPBUILDER && this.shipSelect.getSelectionModel().selectedItemProperty().isNotEqualTo(ShipConfiguration.CURRENT).get()) {
                getDeleteHandler().handle(null);
            }
        }));
        register(EventService.addListener(true, this, RenameSelectedItemEvent.class, event -> {
            if (event.getSelectedTab() == MainTabType.HORIZONS && event.getSelectedChildTab() == HorizonsTabType.SHIPBUILDER && this.shipSelect.getSelectionModel().selectedItemProperty().isNotEqualTo(ShipConfiguration.CURRENT).get()) {
                getRenameHandler().handle(null);
            }
        }));
        register(EventService.addListener(true, this, CreateItemEvent.class, event -> {
            if (event.getSelectedTab() == MainTabType.HORIZONS && event.getSelectedChildTab() == HorizonsTabType.SHIPBUILDER) {
                getCreateHandler().handle(null);
            }
        }));
        register(EventService.addListener(true, this, CopySelectedItemEvent.class, event -> {
            if (event.getSelectedTab() == MainTabType.HORIZONS && event.getSelectedChildTab() == HorizonsTabType.SHIPBUILDER && this.shipSelect.getSelectionModel().selectedItemProperty().isNotEqualTo(ShipConfiguration.CURRENT).and(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() == null || this.shipSelect.getSelectionModel().getSelectedItem().getShipType() == null, this.shipSelect.getSelectionModel().selectedItemProperty()).not()).get()) {
                getCopyHandler().handle(null);
            }
        }));
        register(EventService.addListener(true, this, ResetSelectedItemEvent.class, event -> {
            if (event.getSelectedTab() == MainTabType.HORIZONS && event.getSelectedChildTab() == HorizonsTabType.SHIPBUILDER && this.shipSelect.getSelectionModel().selectedItemProperty().isNotEqualTo(ShipConfiguration.CURRENT).and(Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() == null || this.shipSelect.getSelectionModel().getSelectedItem().getShipType() == null, this.shipSelect.getSelectionModel().selectedItemProperty()).not()).get()) {
                getResetHandler().handle(null);
            }
        }));
        register(EventService.addListener(true, this, CloneSelectedItemEvent.class, event -> {
            if (event.getSelectedTab() == MainTabType.HORIZONS && event.getSelectedChildTab() == HorizonsTabType.SHIPBUILDER && Bindings.createBooleanBinding(() -> this.shipSelect.getSelectionModel().getSelectedItem() == null || this.shipSelect.getSelectionModel().getSelectedItem().getShipType() == null, this.shipSelect.getSelectionModel().selectedItemProperty()).not().get()) {
                getCloneHandler().handle(null);
            }
        }));

    }

    private void applyFontSizingHack(final Integer fontSize) {
        //hack for component resizing on other fontsizes
        final String fontStyle = String.format(FX_FONT_SIZE_DPX, fontSize);
        this.shipSelect.styleProperty().set(fontStyle);
    }

    private void refreshShipSelect() {
        refreshShipSelect(false);
    }

    private void refreshShipSelect(boolean keepIndexAfterDelete) {
        APPLICATION_STATE.getPreferredCommander().ifPresent(commander -> {
            ShipConfigurations shipConfigurations = ShipService.getShipConfigurations(commander);

            int selectedIndex = keepIndexAfterDelete
                    ? shipSelect.getSelectionModel().getSelectedIndex()
                    : -1;

            final Set<ShipConfiguration> allShipConfigurations = shipConfigurations.getAllShipConfigurations();
            this.shipSelect.clear();
            this.shipSelect.addAll(allShipConfigurations.stream().sorted(Comparator.comparing(ShipConfiguration::getName)).toList());

            if (keepIndexAfterDelete && selectedIndex >= 0) {
                shipSelect.getSelectionModel().select(
                        Math.min(selectedIndex, shipSelect.getItems().size() - 1)
                );
            } else {
                shipConfigurations.getSelectedShipConfiguration()
                        .ifPresent(shipSelect.getSelectionModel()::select);
            }
        });
    }

    private void copyShipToClipboard() {
        ClipboardHelper.copyToClipboard(ClipboardHelper.createClipboardShipConfiguration());
    }

    private HorizonsWishlists loadCommanderWishlists(final Commander commander) {
        final HorizonsWishlists wishlists = WishlistService.getHorizonsWishlists(commander);
        if (this.addAllToWishlist != null && this.addChangedToWishlist != null) {

            this.addAllToWishlist.getItems().stream().map(DestroyableMenuItem.class::cast).forEach(DestroyableMenuItem::destroy);
            this.addChangedToWishlist.getItems().stream().map(DestroyableMenuItem.class::cast).forEach(DestroyableMenuItem::destroy);

            this.addChangedToWishlist.getItems().clear();
            this.addAllToWishlist.getItems().clear();

            final List<DestroyableMenuItem> allMenuItems = getMenuItems(commander, wishlists, true);
            final List<DestroyableMenuItem> changedlMenuItems = getMenuItems(commander, wishlists, false);

            this.addAllToWishlist.getItems().addAll(allMenuItems);
            this.addChangedToWishlist.getItems().addAll(changedlMenuItems);

            final DestroyableMenuItem allCreateNew = createNewMenuItem(commander, true);
            final DestroyableMenuItem changedCreateNew = createNewMenuItem(commander, false);

            this.addAllToWishlist.getItems().add(allCreateNew);
            this.addChangedToWishlist.getItems().add(changedCreateNew);
        }
        return wishlists;
    }

    private DestroyableMenuItem createNewMenuItem(Commander commander, boolean all) {
        return MenuItemBuilder.builder()
                .withStyleClass("ships-wishlist-create-new")
                .withText("ship.create.new.wishlist")
                .withOnAction(_ -> {
                    final List<HorizonsWishlistBlueprint> wishlistBlueprints = (List<HorizonsWishlistBlueprint>) HorizonsWishlist.aggregateTenBlueprints(getRequiredWishlistRecipes(all));
                    if (wishlistBlueprints.isEmpty()) {
                        NotificationService.showWarning(NotificationType.ERROR, LocaleService.LocaleString.of("notification.shipbuilder.error.wishlist.title"), LocaleService.LocaleString.of("notification.shipbuilder.error.wishlist.text"));
                    } else {
                        final HorizonsWishlists horizonsWishlists = WishlistService.getHorizonsWishlists(commander);
                        final HorizonsWishlist newWishlist = horizonsWishlists.createWishlist(this.shipSelect.getSelectionModel().getSelectedItem().toString().replace(" (read only)", ""));

                        WishlistService.saveHorizonsWishlists(commander, horizonsWishlists);
                        EventService.publish(new HorizonsWishlistCreatedEvent());
                        EventService.publish(new HorizonsWishlistBlueprintEvent(commander, newWishlist.getUuid(), wishlistBlueprints, Action.ADDED));
                    }
                })
                .build();
    }

    private List<DestroyableMenuItem> getMenuItems(Commander commander, HorizonsWishlists wishlists, boolean all) {
        return wishlists.getAllWishlists().stream()
                .filter(wishlist -> wishlist != HorizonsWishlist.ALL)
                .sorted(Comparator.comparing(HorizonsWishlist::getName))
                .map(wishlist -> MenuItemBuilder.builder()
                        .withNonLocalizedText(wishlist.getName())
                        .withOnAction(_ -> {
                            final List<HorizonsWishlistBlueprint> wishlistBlueprints = getRequiredWishlistRecipes(all);
                            if (wishlistBlueprints.isEmpty()) {
                                NotificationService.showWarning(NotificationType.ERROR, LocaleService.LocaleString.of("notification.shipbuilder.error.wishlist.title"), LocaleService.LocaleString.of("notification.shipbuilder.error.wishlist.text"));
                            } else {
                                EventService.publish(new HorizonsWishlistBlueprintEvent(commander, wishlist.getUuid(), wishlistBlueprints, Action.ADDED));
                            }
                        })
                        .build())
                .toList();
    }

    private List<HorizonsWishlistBlueprint> getRequiredWishlistRecipes(boolean all) {
        final List<HorizonsWishlistBlueprint> wishlistBlueprints = new ArrayList<>();
        APPLICATION_STATE.getPreferredCommander().ifPresent(commander ->
                ShipService.getShipConfigurations(commander).getSelectedShipConfiguration().ifPresent(shipConfiguration -> Stream
                        .concat(
                                Stream.concat(shipConfiguration.getUtilitySlots().stream(), shipConfiguration.getCoreSlots().stream()),
                                Stream.concat(shipConfiguration.getOptionalSlots().stream(), shipConfiguration.getHardpointSlots().stream()))
                        .filter(slot -> !slot.isLegacy())
                        .forEach(slot -> {
                            try {
                                final HorizonsBlueprintName name = ShipModule.getModule(slot.getId()).getName().getPrimary();
                                wishlistBlueprints.addAll(getModuleBlueprints(all, slot, name));
                            } catch (IllegalArgumentException e) {
                                log.error("Failed to add module", e);
                            }
                        })));
        return wishlistBlueprints;
    }
}
