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

import com.google.common.util.concurrent.AtomicDouble;
import javafx.util.Duration;
import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.domain.ships.optional_internals.military.*;
import nl.edomh.ui.shared.builder.BoxBuilder;
import nl.edomh.ui.shared.builder.LabelBuilder;
import nl.edomh.ui.shared.builder.TooltipBuilder;
import nl.edomh.core.domain.ships.ShipModule;
import nl.edomh.core.domain.ships.Slot;
import nl.edomh.core.domain.ships.SlotType;
import nl.edomh.core.enums.ModuleAttribute;
import nl.edomh.core.helper.Formatters;
import nl.edomh.core.service.LocaleService;
import nl.edomh.core.service.event.EventService;
import nl.jixxed.eliteodysseymaterials.service.event.ShipConfigEvent;
import nl.edomh.ui.shared.templates.components.GrowingRegion;
import nl.edomh.ui.shared.templates.destroyables.DestroyableLabel;
import nl.edomh.ui.shared.templates.destroyables.DestroyableTemplate;
import nl.edomh.ui.shared.templates.destroyables.DestroyableTooltip;
import nl.edomh.ui.shared.templates.destroyables.DestroyableVBox;

import java.util.Comparator;
import java.util.Optional;

import static nl.edomh.core.enums.ModuleAttribute.*;

@Slf4j
public class ArmourStats extends Stats implements DestroyableTemplate {
    private Shield armourResistance;
    private Shield armourIntegrity;
    private DestroyableLabel mrpIntegrity;
    private DestroyableLabel mrpProtection;

    public ArmourStats() {
        super();
        initComponents();
        initEventHandling();
    }

    @Override
    public void initComponents() {
        this.getStyleClass().add("armour-stats");
        addTitle("ship.stats.armour");
        armourResistance = new Shield("%", "blue", "armour");
        armourIntegrity = new Shield("\u2795", "red", "armour");

        final DestroyableVBox shields = BoxBuilder.builder()
                .withNodes(armourResistance, armourIntegrity)
                .buildVBox();
        mrpIntegrity = LabelBuilder.builder()
                .withStyleClass("armour-value")
                .withText("ship.stats.armour.mrp.integrity.unit", 0)
                .build();
        mrpProtection = LabelBuilder.builder()
                .withStyleClass("armour-value")
                .withText("ship.stats.armour.mrp.protection.unit", 0)
                .build();
        final DestroyableLabel mrpLabel = LabelBuilder.builder()
                .withText("ship.stats.armour.mrp")
                .build();
        final DestroyableTooltip tooltip = TooltipBuilder.builder()
                .withShowDelay(Duration.ZERO)
                .withText("ship.stats.armour.mrp")
                .build();
        tooltip.install(mrpLabel);
        var integrityLine = BoxBuilder.builder()
                .withNodes(
                        LabelBuilder.builder()
                                .withText("ship.stats.armour.mrp.integrity")
                                .build(),
                        new GrowingRegion(),
                        mrpIntegrity)
                .buildHBox();
        var protectionLine = BoxBuilder.builder()
                .withNodes(
                        LabelBuilder.builder()
                                .withText("ship.stats.armour.mrp.protection")
                                .build(),
                        new GrowingRegion(),
                        mrpProtection)
                .buildHBox();
        this.getNodes().addAll(shields, new GrowingRegion(), mrpLabel, integrityLine, protectionLine);
    }

    @Override
    public void initEventHandling() {
        register(EventService.addListener(true, this, ShipConfigEvent.class, _ -> update()));
    }

    public double stackDamageResistance(double baseResistance, double moduleResistance) {
        // https://forums.frontier.co.uk/threads/kinetic-resistance-calculation.266235/post-4230114
        // https://forums.frontier.co.uk/threads/shield-booster-mod-calculator.286097/post-4998592

        double MIN_LOWER_BOUND = 0.30D;
        double UPPER_BOUND = 0.65D;// MIN_LOWER_BOUND + ( 1 - MIN_LOWER_BOUND ) / 2;
        // Lower bound for diminishing returns
        double lowerBound = Math.max(MIN_LOWER_BOUND, baseResistance);
        // Multiplicative stacking
        double stackedResistance = 1D - ((1D - baseResistance) * (1D - moduleResistance));
        // Apply diminishing returns so that 100% stacking → UPPER_BOUND
        double cappedResistance = lowerBound + (stackedResistance - lowerBound) / (1D - lowerBound) * (UPPER_BOUND - lowerBound);
        // use capped resistance if above minimum lower bound, otherwise use stacked resistance
        double effectiveResistance = (cappedResistance >= MIN_LOWER_BOUND) ? cappedResistance : stackedResistance;

        return effectiveResistance;
    }

    public double calculateResistanceRaw() {
        return (double) getShip().map(ship->ship.getCoreSlots().stream().filter(slot -> slot.getSlotType().equals(SlotType.CORE_ARMOUR)).findFirst().map(Slot::getShipModule).map(shipModule -> shipModule.getAttributeValue(ModuleAttribute.ARMOUR_HARDNESS,false)).orElse(0.0)).orElse(0.0);
    }

    public double calculateResistanceKinetic() {
        return calculateResistance(ModuleAttribute.KINETIC_RESISTANCE);

    }

    protected double calculateResistance(ModuleAttribute moduleAttribute) {
        Comparator<Slot> sort = Comparator.comparing((Slot slot) -> (double) slot.getShipModule().getAttributeValue(moduleAttribute, true));
        return calculateResistance(moduleAttribute, sort);
    }

    protected double calculateResistance(ModuleAttribute moduleAttribute, Comparator<Slot> sort) {
        return getShip().map(ship -> {
            final Optional<Slot> armourSlot = ship.getCoreSlots().stream()
                    .filter(slot -> SlotType.CORE_ARMOUR.equals(slot.getSlotType()))
                    .findFirst()
                    .filter(Slot::isOccupied);
            final AtomicDouble shipResistance = new AtomicDouble((double) armourSlot
                    .map(Slot::getShipModule)
                    .map(sm -> sm.getAttributeValue(moduleAttribute, true))
                    .orElse(0D));

            ship.getOptionalSlots().stream()
                    .filter(slot -> slot.getShipModule() instanceof HullReinforcementPackage
                            || slot.getShipModule() instanceof GuardianHullReinforcementPackage
                            || slot.getShipModule() instanceof MetaAlloyHullReinforcementPackage)
                    .sorted(sort)
                    .forEach(slot -> {
                                double moduleResistance = (double) slot.getShipModule().getAttributeValue(moduleAttribute, true);
                                //anything over 30% gets a double bonus
                                double adaptedModuleResistance = (moduleResistance > 0.3D ? moduleResistance * 2.0D - 0.3D : moduleResistance);
                                shipResistance.set(stackDamageResistance(shipResistance.get(), adaptedModuleResistance));
                            }
                    );
            // Hard cap at 75%
            return Math.min(0.75, shipResistance.get());
        }).orElse(0D) * 100D;
    }

    public double calculateResistanceThermal() {
        return calculateResistance(ModuleAttribute.THERMAL_RESISTANCE);
    }

    public double calculateResistanceExplosive() {
        return calculateResistance(ModuleAttribute.EXPLOSIVE_RESISTANCE);
    }

    public double calculateResistanceCaustic() {
        return calculateResistance(ModuleAttribute.CAUSTIC_RESISTANCE);
    }
    public double calculateResistanceAbsolute() {
        return calculateResistance(ABSOLUTE_RESISTANCE);
    }
    public double calculateResistanceAntiXeno() {
        return 90.0;//calculateResistance(ANTI_XENO_RESISTANCE);
    }
    public double calculateResistancePlasma() {
        return calculateResistance(PLASMA_RESISTANCE);
    }
    public double calculateIntegrityRaw() {
        return getShip().map(ship -> {
            final double shipArmour = ship.getShipSpecs().getArmour();
            final Optional<ShipModule> armour = ship.getCoreSlots().stream().filter(slot -> SlotType.CORE_ARMOUR.equals(slot.getSlotType())).findFirst().map(Slot::getShipModule);
            double hullBoost = (double) armour.map(shipModule -> shipModule.getAttributeValue(ModuleAttribute.HULL_BOOST, true)).orElse(0D);
            hullBoost += ship.getOptionalSlots().stream()
                    .filter(slot -> slot.getShipModule() instanceof HullReinforcementPackage)
                    .mapToDouble(slot -> (double) slot.getShipModule().getAttributeValue(ModuleAttribute.HULL_BOOST, true))
                    .sum();
            double hullReinforcement = ship.getOptionalSlots().stream()
                    .filter(slot -> slot.getShipModule() instanceof HullReinforcementPackage
                            || slot.getShipModule() instanceof GuardianHullReinforcementPackage
                            || slot.getShipModule() instanceof MetaAlloyHullReinforcementPackage)
                    .mapToDouble(slot -> (double) slot.getShipModule().getAttributeValue(ModuleAttribute.HULL_REINFORCEMENT, true))
                    .sum();
            return (shipArmour * (1D + hullBoost)) + hullReinforcement;
        }).orElse(0D);
    }

    public double calculateIntegrityKinetic() {
        return (calculateIntegrityRaw() / (1 - calculateResistanceKinetic() / 100));
    }

    public double calculateIntegrityThermal() {
        return (calculateIntegrityRaw() / (1 - calculateResistanceThermal() / 100));
    }

    public double calculateIntegrityExplosive() {
        return (calculateIntegrityRaw() / (1 - calculateResistanceExplosive() / 100));
    }

    public double calculateIntegrityCaustic() {
        return (calculateIntegrityRaw() / (1 - calculateResistanceCaustic() / 100));
    }
    public double calculateIntegrityAbsolute() {
        return (calculateIntegrityRaw() / (1 - calculateResistanceAbsolute() / 100));
    }
    public double calculateIntegrityAntiXeno() {
        return (calculateIntegrityRaw() / (1 - calculateResistanceAntiXeno() / 100));
    }
    public double calculateIntegrityPlasma() {
        return (calculateIntegrityRaw() / (1 - calculateResistancePlasma() / 100));
    }

    private double calculateMRPProtection() {
        double protection = getShip().map(ship ->
                ship.getOptionalSlots().stream()
                        .filter(slot -> slot.getShipModule() instanceof ModuleReinforcementPackage || slot.getShipModule() instanceof GuardianModuleReinforcementPackage)
                        .map(slot -> (double) slot.getShipModule().getAttributeValue(ModuleAttribute.MODULE_DEFENCE_ABSORPTION, true))
                        .reduce(1D, (a, b) -> a *= 1 - b)
        ).orElse(1D);
        return (1 - protection) * 100;
    }

    private double calculateMRPIntegrity() {
        return getShip().map(ship ->
                ship.getOptionalSlots().stream()
                        .filter(slot -> slot.getShipModule() instanceof ModuleReinforcementPackage || slot.getShipModule() instanceof GuardianModuleReinforcementPackage)
                        .map(slot -> (double) slot.getShipModule().getAttributeValue(ModuleAttribute.INTEGRITY, true))
                        .reduce(0D, (a, b) -> a += b)
        ).orElse(0D);
    }

    @Override
    protected void update() {
        armourResistance.updateValues(calculateResistanceKinetic(), calculateResistanceThermal(), calculateResistanceCaustic(), calculateResistanceExplosive(), calculateResistancePlasma(), calculateResistanceAbsolute(), calculateResistanceAntiXeno());
        armourIntegrity.updateValues(calculateIntegrityKinetic(), calculateIntegrityThermal(), calculateIntegrityCaustic(), calculateIntegrityExplosive(), calculateIntegrityPlasma(), calculateIntegrityAbsolute(), calculateIntegrityAntiXeno());
        mrpIntegrity.addBinding(mrpIntegrity.textProperty(), LocaleService.getStringBinding("ship.stats.armour.mrp.integrity.unit", Formatters.NUMBER_FORMAT_0.format(calculateMRPIntegrity())));
        mrpProtection.addBinding(mrpProtection.textProperty(), LocaleService.getStringBinding("ship.stats.armour.mrp.protection.unit", Formatters.NUMBER_FORMAT_0.format(calculateMRPProtection())));
    }

}
