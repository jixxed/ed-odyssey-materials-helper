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

import nl.edomh.ui.shared.builder.BoxBuilder;
import nl.edomh.core.domain.ships.Mark;
import nl.edomh.core.domain.ships.PowerProfile;
import nl.edomh.core.domain.ships.Ship;
import nl.edomh.core.domain.ships.ShipType;
import nl.edomh.core.enums.PassengerCabinType;
import nl.edomh.core.helper.Formatters;
import nl.edomh.core.service.LocaleService;
import nl.edomh.core.service.event.EventService;
import nl.edomh.ui.shared.templates.destroyables.DestroyableHBox;
import nl.jixxed.eliteodysseymaterials.service.event.ShipConfigEvent;
import nl.edomh.ui.shared.templates.components.GrowingRegion;
import nl.edomh.ui.shared.templates.destroyables.DestroyableEventTemplate;
import nl.edomh.ui.shared.templates.destroyables.DestroyableLabel;

public class ShipStats extends Stats implements DestroyableEventTemplate {
    private DestroyableLabel price;
    private DestroyableLabel rebuy;
    private DestroyableLabel mass;
    private DestroyableLabel mlf;
    private DestroyableLabel slf;
    private DestroyableLabel crew;
    private DestroyableLabel boostInterval;
    private DestroyableLabel boostCost;
    private DestroyableLabel manoeuvrability;
    private DestroyableLabel cabinCapacity;
    private DestroyableHBox fighterBayLine;
    private DestroyableHBox manoeuvrabilityLine;
    private DestroyableHBox cabinCapacityLine;

    public ShipStats() {
        super();
        initComponents();
        initEventHandling();
    }

    @Override
    public void initComponents() {
        this.getStyleClass().add("ship-stats");
        addTitle("ship.stats.ship");
        this.price = createValueLabel("ship.stats.price.price.value", Formatters.NUMBER_FORMAT_0.format(0D));
        this.rebuy = createValueLabel("ship.stats.price.rebuy.value", Formatters.NUMBER_FORMAT_0.format(0D));
        this.mass = createValueLabel("ship.stats.ship.mass.value", Formatters.NUMBER_FORMAT_1.format(0D));
        this.mlf = createValueLabel("ship.stats.ship.mlf.value", Formatters.NUMBER_FORMAT_0.format(0D));
        this.slf = createValueLabel("ship.stats.ship.slf.value", Formatters.NUMBER_FORMAT_0.format(0D));
        this.crew = createValueLabel("ship.stats.ship.crew.value", Formatters.NUMBER_FORMAT_0.format(0D));
        this.boostCost = createValueLabel("ship.stats.ship.boostcost.value", Formatters.NUMBER_FORMAT_0.format(0D));
        this.boostInterval = createValueLabel("ship.stats.ship.boostinterval.value", Formatters.NUMBER_FORMAT_1.format(0D));
        this.manoeuvrability = createValueLabel("ship.stats.ship.manoeuvrability.value", Formatters.NUMBER_FORMAT_0.format(0D));
        this.cabinCapacity = createValueLabel("ship.stats.ship.cabincapacity.value", Formatters.NUMBER_FORMAT_0.format(0D), Formatters.NUMBER_FORMAT_0.format(0D), Formatters.NUMBER_FORMAT_0.format(0D), Formatters.NUMBER_FORMAT_0.format(0D));

        this.getNodes().add(BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.price.price"), new GrowingRegion(), this.price)
                .buildHBox());
        this.getNodes().add(BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.price.rebuy"), new GrowingRegion(), this.rebuy)
                .buildHBox());
        this.getNodes().add(BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.ship.mass"), new GrowingRegion(), this.mass)
                .buildHBox());
        this.getNodes().add(BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.ship.mlf"), new GrowingRegion(), this.mlf)
                .buildHBox());
        fighterBayLine = BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.ship.slf"), new GrowingRegion(), this.slf)
                .buildHBox();
        this.getNodes().add(this.fighterBayLine);
        this.getNodes().add(BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.ship.crew"), new GrowingRegion(), this.crew)
                .buildHBox());
        this.getNodes().add(BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.ship.boostinterval"), new GrowingRegion(), this.boostInterval)
                .buildHBox());
        this.getNodes().add(BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.ship.boostcost"), new GrowingRegion(), this.boostCost)
                .buildHBox());
        manoeuvrabilityLine = BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.ship.manoeuvrability"), new GrowingRegion(), this.manoeuvrability)
                .buildHBox();
        this.getNodes().add(manoeuvrabilityLine);
        cabinCapacityLine = BoxBuilder.builder()
                .withStyleClass("stat-line")
                .withNodes(createLabel("ship.stats.ship.cabincapacity"), new GrowingRegion(), this.cabinCapacity)
                .buildHBox();
        this.getNodes().add(cabinCapacityLine);
    }

    @Override
    public void initEventHandling() {
        register(EventService.addListener(true, this, ShipConfigEvent.class, event -> update()));
    }

//    private void createEntry(String titleKey, Ship ship, HorizonsModifier modifier) {
//        flow.getNodes().add(BoxBuilder.builder()
//                .withNodes(title(titleKey), value(modifier.format(ship.getShipSpecs().get(modifier))))
//                .buildVBox());
//
//    }

//    private DestroyableLabel title(String titleKey) {
//        return LabelBuilder.builder()
//                .withStyleClass("title")
//                .withText(titleKey)
//                .build();
//    }
//
//    private DestroyableLabel value(String text) {
//        return LabelBuilder.builder()
//                .withStyleClass("value")
//                .withNonLocalizedText(text)
//                .build();
//    }


    @Override
    protected void update() {
        this.price.addBinding(this.price.textProperty(), LocaleService.getStringBinding("ship.stats.price.price.value", Formatters.NUMBER_FORMAT_0.format(calculatePrice())));
        this.rebuy.addBinding(this.rebuy.textProperty(), LocaleService.getStringBinding("ship.stats.price.rebuy.value", Formatters.NUMBER_FORMAT_0.format(calculateRebuy())));
        this.mass.addBinding(this.mass.textProperty(), LocaleService.getStringBinding("ship.stats.ship.mass.value", Formatters.NUMBER_FORMAT_1.format(calculateMass())));
        this.mlf.addBinding(this.mlf.textProperty(), LocaleService.getStringBinding("ship.stats.ship.mlf.value", Formatters.NUMBER_FORMAT_0.format(calculateMlf())));
        this.slf.addBinding(this.slf.textProperty(), LocaleService.getStringBinding(calculateSlf() ? "ship.view.yes" : "ship.view.no"));
        this.crew.addBinding(this.crew.textProperty(), LocaleService.getStringBinding("ship.stats.ship.crew.value", Formatters.NUMBER_FORMAT_0.format(calculateCrew())));
        this.boostCost.addBinding(this.boostCost.textProperty(), LocaleService.getStringBinding("ship.stats.ship.boostcost.value", Formatters.NUMBER_FORMAT_0.format(calculateBoostCost())));
        this.boostInterval.addBinding(this.boostInterval.textProperty(), LocaleService.getStringBinding("ship.stats.ship.boostinterval.value", Formatters.NUMBER_FORMAT_1.format(calculateBoostInterval())));
        this.manoeuvrability.addBinding(this.manoeuvrability.textProperty(), LocaleService.getStringBinding("ship.stats.ship.manoeuvrability.value", Formatters.NUMBER_FORMAT_0.format(calculateManoeuvrability())));
        this.cabinCapacity.addBinding(this.cabinCapacity.textProperty(), LocaleService.getStringBinding("ship.stats.ship.cabincapacity.value",
                Formatters.NUMBER_FORMAT_0.format(calculateCabinCapacity(PassengerCabinType.ECONOMY)),
                Formatters.NUMBER_FORMAT_0.format(calculateCabinCapacity(PassengerCabinType.BUSINESS)),
                Formatters.NUMBER_FORMAT_0.format(calculateCabinCapacity(PassengerCabinType.FIRSTCLASS)),
                Formatters.NUMBER_FORMAT_0.format(calculateCabinCapacity(PassengerCabinType.LUXURY))));
        boolean notFighter = getShip().map(ship -> !ship.isFighter()).orElse(false);
        fighterBayLine.setVisible(notFighter);
        fighterBayLine.setManaged(notFighter);
        manoeuvrabilityLine.setVisible(notFighter);
        manoeuvrabilityLine.setManaged(notFighter);
        cabinCapacityLine.setVisible(notFighter);
        cabinCapacityLine.setManaged(notFighter);
    }

    private double calculateBoostCost() {
        return (double) getShip().map(ship -> ship.getShipSpecs().getBoostCost()).orElse(Double.NaN);
    }
    private double calculateBoostInterval() {
        return (double) getShip().map(ship -> ship.getShipSpecs().getBoostInterval()).orElse(Double.NaN);
    }


    private PowerProfile calculateRetractedPower() {
        return getShip().map(Ship::getRetractedPower).orElseGet(PowerProfile::new);
    }

    private double calculateCabinCapacity(PassengerCabinType cabinType) {
        return getShip().map(ship -> ship.getMaxPassenger(cabinType)).orElse(0D);
    }

    private long calculateRebuy() {
        return getShip().map(Ship::getRebuy).orElse(0L);
    }

    private long calculatePrice() {
        return getShip().map(Ship::getTotalPrice).orElse(0L);
    }

    private double calculateMass() {
        return getShip().map(ship -> ship.getEmptyMass() + ship.getCurrentCargo() + ship.getCurrentFuel() + ship.getCurrentFuelReserve()).orElse(0D);
    }

    private double calculateMlf() {
        return getShip().map(ship -> (double) ship.getShipSpecs().getMassLock()).orElse(0D);
    }

    private boolean calculateSlf() {
        return getShip().map(Ship::getShipType).map(type -> type.getFighterBay() != Mark.NONE).orElse(Boolean.FALSE);
    }

    private int calculateCrew() {
        return getShip().map(Ship::getShipType).map(ShipType::getMultiCrewSeats).orElse(0);
    }

    private double calculateManoeuvrability() {
        return getShip().map(ship -> (double) ship.getShipSpecs().getManoeuvrability()).orElse(0D);
    }
}
