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

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.ObservableEmitter;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import javafx.application.Platform;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.domain.ApplicationState;
import nl.edomh.core.domain.ShipConfig;
import nl.edomh.core.domain.ShipConfiguration;
import nl.edomh.core.domain.ShipConfigurations;
import nl.edomh.core.domain.ships.FighterVariant;
import nl.edomh.core.domain.ships.Ship;
import nl.edomh.core.domain.ships.Slot;
import nl.edomh.core.enums.HardpointGroup;
import nl.edomh.core.service.LocaleService;
import nl.edomh.core.service.event.EventService;
import nl.edomh.core.service.event.StatusEvent;
import nl.edomh.core.service.ships.ShipMapper;
import nl.edomh.core.service.ships.ShipService;
import nl.edomh.ui.shared.builder.*;
import nl.edomh.ui.shared.templates.components.GrowingRegion;
import nl.edomh.ui.shared.templates.components.MinMaxIntField;
import nl.edomh.ui.shared.templates.components.PipSelect;
import nl.edomh.ui.shared.templates.destroyables.*;
import nl.jixxed.eliteodysseymaterials.service.event.HardpointGroupSelectedEvent;
import nl.jixxed.eliteodysseymaterials.service.event.HorizonsShipSelectedEvent;
import nl.jixxed.eliteodysseymaterials.service.event.ShipBuilderEvent;
import nl.jixxed.eliteodysseymaterials.service.event.ShipConfigEvent;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Slf4j
public class Config extends Stats implements DestroyableEventTemplate {

    private static final ApplicationState APPLICATION_STATE = ApplicationState.getInstance();
    private PipSelect systemPipSelect;
    private PipSelect enginePipSelect;
    private PipSelect weaponPipSelect;
    private MinMaxIntField cargo;
    private MinMaxIntField fuel;
    private DestroyableSlider fuelreserve;
    private DestroyableCheckBox live;
    private ConfigPowerControl powerControl;
    private DestroyableLabel cargoLabel;
    private DestroyableLabel fuelLabel;
    private Disposable subscribe;
    private DestroyableHBox cargoHatchPower;
    private DestroyableComboBox<FighterVariant> fighterVariants;
    private DestroyableHBox variantsLine;

    public Config() {
        super();
        initComponents();
        initEventHandling();
    }

    private static Boolean isCurrentShip() {
        return APPLICATION_STATE.getPreferredCommander()
                .flatMap(commander -> ShipService.getShipConfigurations(commander).getSelectedShipConfiguration())
                .map(shipConfiguration -> ShipConfiguration.CURRENT == shipConfiguration)
                .orElse(Boolean.FALSE);
    }

    @Override
    public void initComponents() {
        this.getStyleClass().add("config");
        addTitle("ship.stats.config");
        systemPipSelect = new PipSelect(8);
        enginePipSelect = new PipSelect(8);
        weaponPipSelect = new PipSelect(8);
        Double maxFuelReserve = this.getShip().map(Ship::getMaxFuelReserve).orElse(0D);
        int maxFuel = this.getShip().map(Ship::getMaxFuel).orElse(0D).intValue();
        int maxCargo = this.getShip().map(Ship::getMaxCargo).orElse(0D).intValue();
        live = CheckBoxBuilder.builder()
                .withSelected(ApplicationState.getInstance().isLiveStats())
                .withSelectedProperty((_, _, newValue) -> {
                    ApplicationState.getInstance().setLiveStats(Boolean.TRUE.equals(newValue));
                    EventService.publish(new ShipConfigEvent(ShipConfigEvent.Type.LIVE));
                })
                .withDisable(!isCurrentShip())
                .build();
        FighterVariant[] items = getShip()
                .filter(ship -> ship.getVariants() != null)
                .map(ship -> ship.getVariants().keySet().stream().sorted(Comparator.comparing(FighterVariant::toString)).toArray(FighterVariant[]::new))
                .orElse(new FighterVariant[0]);
        fighterVariants = ComboBoxBuilder.builder(FighterVariant.class)
                .withItemsProperty(LocaleService.getListBinding(items))
                .withSelected(getShip().map(Ship::getCurrentVariant).orElse(null))
                .withValueChangeListener((_, oldValue, newValue) -> {
                    if (newValue != null && newValue != oldValue) {
                        if (APPLICATION_STATE.getShip() != null && APPLICATION_STATE.getShip().getCurrentVariant() != newValue) {
                            APPLICATION_STATE.getPreferredCommander().ifPresent(commander -> {
                                final ShipConfigurations shipConfigurations = ShipService.getShipConfigurations(commander);
                                final Optional<ShipConfiguration> selectedShipConfiguration = shipConfigurations.getSelectedShipConfiguration();
                                selectedShipConfiguration.ifPresent(shipConfiguration -> {
                                    APPLICATION_STATE.getShip().setFighterLoadout(newValue);
                                    ShipMapper.toShipConfiguration(APPLICATION_STATE.getShip(), shipConfiguration, shipConfiguration.getName());
                                    ShipService.saveShipConfigurations(commander, shipConfigurations);
                                    EventService.publish(new HorizonsShipSelectedEvent(shipConfiguration.getUuid()));
                                });
                            });
                        }
                    }
                })
                .asLocalized()
                .build();


        fuel = new MinMaxIntField(0, maxFuel, this.getShip().map(Ship::getCurrentFuel).orElse(0D).intValue());

        fuelreserve = SliderBuilder.builder()
                .withStyleClass("fuelreserve")
                .withMin(0)
                .withMax(maxFuelReserve)
                .withValue(this.getShip().map(Ship::getCurrentFuelReserve).orElse(0D))
                .withDisableProperty(live.selectedProperty())
                .build();

        cargo = new MinMaxIntField(0, maxCargo, this.getShip().map(Ship::getCurrentCargo).orElse(0D).intValue());
        powerControl = new ConfigPowerControl();
        fuelLabel = createLabel("ship.stats.config.fuel", String.valueOf(maxFuel));
        cargoLabel = createLabel("ship.stats.config.cargo", String.valueOf(maxCargo));
        fuel.addBinding(fuel.disableProperty(), live.selectedProperty());
        cargo.addBinding(cargo.disableProperty(), live.selectedProperty());
        systemPipSelect.addBinding(systemPipSelect.disableProperty(), live.selectedProperty());
        enginePipSelect.addBinding(enginePipSelect.disableProperty(), live.selectedProperty());
        weaponPipSelect.addBinding(weaponPipSelect.disableProperty(), live.selectedProperty());
        DestroyableVBox controls = BoxBuilder.builder()
                .withStyleClass("config-controls")
                .buildVBox();
        controls.getNodes().add(BoxBuilder.builder()
                .withStyleClass("control-line")
                .withNodes(createLabel("ship.stats.config.live"), new GrowingRegion(), live)
                .buildHBox());
        controls.getNodes().add(BoxBuilder.builder()
                .withStyleClass("control-line")
                .withNodes(createLabel("ship.stats.config.fuelreserve"), new GrowingRegion(), fuelreserve)
                .buildHBox());
        controls.getNodes().add(BoxBuilder.builder()
                .withStyleClass("control-line")
                .withNodes(fuelLabel, new GrowingRegion(), fuel)
                .buildHBox());
        controls.getNodes().add(BoxBuilder.builder()
                .withStyleClass("control-line")
                .withNodes(cargoLabel, new GrowingRegion(), cargo)
                .buildHBox());
        controls.getNodes().add(BoxBuilder.builder()
                .withStyleClass("control-line")
                .withNodes(createSmallLabel("ship.stats.config.system"), new GrowingRegion(), systemPipSelect)
                .buildHBox());
        controls.getNodes().add(BoxBuilder.builder()
                .withStyleClass("control-line")
                .withNodes(createSmallLabel("ship.stats.config.engine"), new GrowingRegion(), enginePipSelect)
                .buildHBox());
        controls.getNodes().add(BoxBuilder.builder()
                .withStyleClass("control-line")
                .withNodes(createSmallLabel("ship.stats.config.weapon"), new GrowingRegion(), weaponPipSelect)
                .buildHBox());
        cargoHatchPower = BoxBuilder.builder()
                .withStyleClass("control-line")
                .withNodes(createLabel("ship.stats.config.cargo_hatch"), new GrowingRegion(), powerControl)
                .withVisibility(this.getShip().map(Ship::getCargoHatch).map(Slot::isOccupied).orElse(false))
                .withManaged(this.getShip().map(Ship::getCargoHatch).map(Slot::isOccupied).orElse(false))
                .buildHBox();
        controls.getNodes().add(cargoHatchPower);

        DestroyableToggleButton[] buttons = Arrays.stream(HardpointGroup.values()).map(group -> {
            final DestroyableToggleButton groupButton = ToggleButtonBuilder.builder()
                    .withStyleClass("group-toggle")
                    .withNonLocalizedText(group.name())
                    .build();
            groupButton.setSelected(true);
            groupButton.setFocusTraversable(false);
            groupButton.selectedProperty().addListener((_, _, newValue) -> {
                EventService.publish(new HardpointGroupSelectedEvent(group, Boolean.TRUE.equals(newValue)));
            });
            HBox.setHgrow(groupButton, Priority.ALWAYS);
            return groupButton;
        }).toArray(DestroyableToggleButton[]::new);

        DestroyableHBox box = BoxBuilder.builder()
                .withStyleClass("toggles")
                .withNodes(buttons)
                .buildHBox();

        controls.getNodes().add(LabelBuilder.builder().withStyleClass("weapon-group-title").withText("ship.stats.config.weapon.groups").build());
        controls.getNodes().add(box);
        boolean isFighter = this.getShip().map(Ship::isFighter).orElse(Boolean.FALSE);
        variantsLine = BoxBuilder.builder()
                .withStyleClass("control-line")
                .withVisibility(isFighter)
                .withManaged(isFighter)
                .withNodes(createSmallLabel("ship.stats.config.variant"), new GrowingRegion(), fighterVariants)
                .buildHBox();
        controls.getNodes().add(variantsLine);
        this.getNodes().add(controls);
        systemPipSelect.addChangeListener(systemPipSelect.valueProperty(), (_, _, newValue) -> {
            ApplicationState.getInstance().setSystemPips(newValue.intValue());
            EventService.publish(new ShipConfigEvent(ShipConfigEvent.Type.PIPS));
        });
        enginePipSelect.addChangeListener(enginePipSelect.valueProperty(), (_, _, newValue) -> {
            ApplicationState.getInstance().setEnginePips(newValue.intValue());
            EventService.publish(new ShipConfigEvent(ShipConfigEvent.Type.PIPS));
        });
        weaponPipSelect.addChangeListener(weaponPipSelect.valueProperty(), (_, _, newValue) -> {
            ApplicationState.getInstance().setWeaponPips(newValue.intValue());
            EventService.publish(new ShipConfigEvent(ShipConfigEvent.Type.PIPS));
        });
        fuel.addChangeListener(fuel.valueProperty(), (_, _, newValue) -> {
            this.getShip().ifPresent(ship -> ship.setCurrentFuel(newValue.doubleValue()));
            EventService.publish(new ShipConfigEvent(ShipConfigEvent.Type.WEIGHT));
            if (Boolean.FALSE.equals(isCurrentShip())) {
                EventService.publish(new ShipBuilderEvent());
            }
        });
        cargo.addChangeListener(cargo.valueProperty(), (_, _, newValue) -> {
            this.getShip().ifPresent(ship -> ship.setCurrentCargo(newValue.doubleValue()));
            EventService.publish(new ShipConfigEvent(ShipConfigEvent.Type.WEIGHT));
            if (Boolean.FALSE.equals(isCurrentShip())) {
                EventService.publish(new ShipBuilderEvent());
            }
        });
        subscribe = Observable
                .create((ObservableEmitter<Number> emitter) -> fuelreserve.addChangeListener(fuelreserve.valueProperty(), (_, _, newValue) -> emitter.onNext(newValue)))
                .debounce(100, TimeUnit.MILLISECONDS)
                .observeOn(Schedulers.io())
                .subscribe(newValue -> Platform.runLater(() -> {
                    this.getShip().ifPresent(ship -> ship.setCurrentFuelReserve(newValue.doubleValue()));
                    EventService.publish(new ShipConfigEvent(ShipConfigEvent.Type.WEIGHT));
                    if (Boolean.FALSE.equals(isCurrentShip())) {
                        EventService.publish(new ShipBuilderEvent());
                    }
                }));

        this.live.addChangeListener(live.selectedProperty(), (_, _, newValue) -> {
            if (Boolean.TRUE.equals(newValue)) {
                final Optional<ShipConfig> shipConfigOptional = ApplicationState.getInstance().getShipConfig();
                shipConfigOptional.ifPresent(shipConfig -> {
                    updateConfig(shipConfig.getFuelCapacity(), shipConfig.getFuelReserve(), shipConfig.getCargoCapacity(), shipConfig.getSystemPips(), shipConfig.getEnginePips(), shipConfig.getWeaponPips());
                });
            }
        });
    }

    private void updateConfig(BigDecimal fuelCapacity, BigDecimal fuelReserve, BigDecimal cargoCapacity, Integer systemPips, Integer enginePips, Integer weaponPips) {
        fuel.setValue(fuelCapacity.intValue());
        fuelreserve.setValue(fuelReserve.doubleValue());
        cargo.setValue(cargoCapacity.intValue());
        systemPipSelect.setValue(systemPips);
        enginePipSelect.setValue(enginePips);
        weaponPipSelect.setValue(weaponPips);
    }

    @Override
    public void initEventHandling() {
        register(EventService.addListener(true, this, HorizonsShipSelectedEvent.class, event -> {
            double maxFuelReserve = this.getShip().map(Ship::getMaxFuelReserve).orElse(0D);
            int maxFuel = this.getShip().map(Ship::getMaxFuel).orElse(0D).intValue();
            int maxCargo = this.getShip().map(Ship::getMaxCargo).orElse(0D).intValue();
            fuel.setMaxValue(maxFuel);
            fuel.setValue(getShip().map(Ship::getCurrentFuel).orElse(0D).intValue());
            fuelreserve.setMax(maxFuelReserve);
            fuelreserve.setValue(getShip().map(Ship::getCurrentFuelReserve).orElse(0D));
            cargo.setMaxValue(maxCargo);
            cargo.setValue(getShip().map(Ship::getCurrentCargo).orElse(0D).intValue());
            cargoHatchPower.setVisible(this.getShip().map(Ship::getCargoHatch).map(Slot::isOccupied).orElse(false));
            cargoHatchPower.setManaged(this.getShip().map(Ship::getCargoHatch).map(Slot::isOccupied).orElse(false));
            this.getShip().ifPresent(ship -> {
                powerControl.updatePower(ship.getCargoHatch().getShipModule());
            });
            log.debug("Ship selected: {}, isCurrentShip: {}", event.getShipUUID(), isCurrentShip());
            this.live.setSelected(this.live.isSelected() && isCurrentShip());
            this.live.setDisable(!isCurrentShip());
            this.getShip().ifPresentOrElse(
                    ship -> {
                        if (ship.isFighter()) {
                            variantsLine.setVisible(true);
                            variantsLine.setManaged(true);
                            fighterVariants.setItems(LocaleService.getListBinding(ship.getVariants().keySet().stream().sorted(Comparator.comparing(FighterVariant::toString)).toArray(FighterVariant[]::new)));
                            log.info("Variant: {}", ship.getCurrentVariant());
                            fighterVariants.getSelectionModel().select(ship.getCurrentVariant());
                        } else {
                            fighterVariants.getItems().clear();
                            variantsLine.setVisible(false);
                            variantsLine.setManaged(false);
                        }
                    },
                    () -> {
                        fighterVariants.getItems().clear();
                        variantsLine.setVisible(false);
                        variantsLine.setManaged(false);
                    });

        }));
        register(EventService.addListener(true, this, StatusEvent.class, event -> {
            if (ApplicationState.getInstance().isLiveStats()) {
                updateConfig(
                        event.getFuelCapacity(),
                        event.getFuelReserve(),
                        event.getCargoCapacity(),
                        event.getSystemPips(),
                        event.getEnginePips(),
                        event.getWeaponPips());
            }
        }));
        register(EventService.addListener(true, this, ShipBuilderEvent.class, event -> {
            update();
        }));
    }

    @Override
    protected void update() {
        int maxFuel = this.getShip().map(Ship::getMaxFuel).orElse(0D).intValue();
        int maxCargo = this.getShip().map(Ship::getMaxCargo).orElse(0D).intValue();

        if (fuel.getMaxValue() != maxFuel) {
            fuel.setMaxValue(maxFuel);
            fuelLabel.addBinding(fuelLabel.textProperty(), LocaleService.getStringBinding("ship.stats.config.fuel", maxFuel));
        }

        cargo.setMaxValue(maxCargo);
        cargoLabel.addBinding(cargoLabel.textProperty(), LocaleService.getStringBinding("ship.stats.config.cargo", maxCargo));

        this.getShip().ifPresent(ship -> {
            powerControl.updatePower(ship.getCargoHatch().getShipModule());
        });
    }


    @Override
    public void destroyInternal() {
        super.destroyInternal();
        if (subscribe != null) {
            subscribe.dispose();
        }
    }
}
