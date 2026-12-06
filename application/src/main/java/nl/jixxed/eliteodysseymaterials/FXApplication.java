/*
 * Copyright (c) 2026 Jixxed
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package nl.jixxed.eliteodysseymaterials;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.sentry.Attachment;
import io.sentry.Hint;
import io.sentry.Sentry;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.MapChangeListener;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import jfxtras.styles.jmetro.JMetro;
import jfxtras.styles.jmetro.Style;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.ResourceProvider;
import nl.edomh.core.constants.AppConstants;
import nl.edomh.core.constants.OsConstants;
import nl.edomh.core.constants.PreferenceConstants;
import nl.edomh.core.domain.ApplicationState;
import nl.edomh.core.domain.Commander;
import nl.edomh.core.enums.ApplicationLocale;
import nl.edomh.core.enums.FontSize;
import nl.edomh.core.enums.JournalEventType;
import nl.edomh.core.enums.StyleSheet;
import nl.edomh.core.helper.OsCheck;
import nl.edomh.core.parser.FileProcessor;
import nl.edomh.core.service.*;
import nl.edomh.core.service.eddn.ScanOrganicMapper;
import nl.edomh.core.service.event.*;
import nl.edomh.core.watchdog.*;
import nl.edomh.core.watchdog.FileService;
import nl.edomh.ui.shared.helper.ScalingHelper;
import nl.edomh.ui.shared.service.NotificationService;
import nl.edomh.ui.shared.service.event.*;
import nl.jixxed.eliteodysseymaterials.helper.DeeplinkHelper;
import nl.jixxed.eliteodysseymaterials.service.ARService;
import nl.jixxed.eliteodysseymaterials.service.event.*;
import nl.jixxed.eliteodysseymaterials.service.window.FXWinUtil;
import nl.jixxed.eliteodysseymaterials.templates.ApplicationScreen;
import nl.jixxed.eliteodysseymaterials.templates.LoadingScreen;
import nl.jixxed.eliteodysseymaterials.templates.dialog.EDDNDialog;
import nl.jixxed.eliteodysseymaterials.templates.dialog.StartDialog;
import nl.jixxed.eliteodysseymaterials.templates.dialog.URLSchemeDialog;
import nl.jixxed.eliteodysseymaterials.templates.dialog.VersionDialog;
import nl.jixxed.github.sponsor.SponsorService;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.controlsfx.control.Notifications;
import org.controlsfx.control.SegmentedBar;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static nl.jixxed.eliteodysseymaterials.helper.DeeplinkHelper.deeplinkConsumer;

@Slf4j
public class FXApplication extends Application {

    public static final ApplicationState APPLICATION_STATE = ApplicationState.getInstance();
    private static final ScheduledExecutorService SCHEDULED_EXECUTOR = Executors.newSingleThreadScheduledExecutor();

    private ApplicationScreen applicationScreen;
    private TimeStampedGameStateWatcher timeStampedCargoWatcher;
    private TimeStampedGameStateWatcher timeStampedShipLockerWatcher;
    private TimeStampedGameStateWatcher timeStampedBackPackWatcher;
    private GameStateWatcher fleetCarrierWatcher;
    private GameStateWatcher squadronWatcher;
    private GameStateWatcher arxWatcher;
    private StateFileWatcher statusWatcher;
    private final CommanderWatcher commanderWatcher = new CommanderWatcher();
    private final JournalWatcher journalWatcher = new JournalWatcher();
    private final DeeplinkWatcher deeplinkWatcher = new DeeplinkWatcher();
    private Stage primaryStage;
    private TimeStampedGameStateWatcher shipyardWatcher;
    private TimeStampedGameStateWatcher outfittingWatcher;
    private TimeStampedGameStateWatcher marketWatcher;
    private TimeStampedGameStateWatcher navrouteWatcher;
    private TimeStampedGameStateWatcher modulesinfoWatcher;
    private TimeStampedGameStateWatcher fcMaterialsWatcher;
    private final java.util.List<EventListener<?>> eventListeners = new ArrayList<>();

    private boolean initialized = false;
    private final AtomicReference<EventListener<CommanderAllListedEvent>> deeplinkReference = new AtomicReference<>();
    private LoadingScreen loadingScreen;
    private StackPane content;
    private Scene scene;

    @Getter
    private static FXApplication instance;
    private Disposable subscribe;

    public FXApplication() {
        instance = this;
    }

    public Stage getPrimaryStage() {
        return this.primaryStage;
    }

    @Override
    public void start(final Stage primaryStage) {
        WebBrowserProvider.init(url -> getHostServices().showDocument(url));
        EventService.setFxEventConsumer(Platform::runLater);
        System.setProperty("de.jensd.fx.glyphs.fontawesome.disableCSS", "true");
//        DeeplinkHelper.setFxApplication(this);
        SponsorService.init(OsConstants.getSponsorToken());
        FavouriteService.init();
        NotificationService.init();
        DatabaseService.init();
        ScrapeState.init();
        LocationService.init();
        PinnedBlueprintService.init();
        ScalingHelper.init();
        FileSyncService.init();
        ColonisationService.init();
        MiningService.init();
        PermitService.init();
        LedgerService.init();
        EliteMQService.init();
        ScanOrganicMapper.init();
        if (Boolean.FALSE.equals(PreferencesService.getPreference(PreferenceConstants.TRACKING_OPT_OUT, false))) {
//            HighGradeEmissionService.initialize();
        }
        EDDNService.init();
        TraderBrokerService.init();
        initEventHandling();
        try {
            try {
                final GraphicsEnvironment ge =
                        GraphicsEnvironment.getLocalGraphicsEnvironment();
                ge.registerFont(Font.createFont(Font.TRUETYPE_FONT, ResourceProvider.getResourceAsStream("nl/edomh/ui/shared/fonts/eurocaps.ttf")));
                ge.registerFont(Font.createFont(Font.TRUETYPE_FONT, ResourceProvider.getResourceAsStream("nl/edomh/ui/shared/fonts/832-font.ttf")));
            } catch (final IOException | FontFormatException e) {
                //Handle exception
            }
            PreferencesService.setPreference(PreferenceConstants.APP_SETTINGS_VERSION, Secrets.getOrDefault("app.version", "dev"));
            whatsnewPopup();
            urlSchemePopup();
            eddnPopup();
            versionPopup();
            MaterialTrackingService.initialize();
//            HighGradeEmissionService.initialize();
            CAPIService.getInstance();
            this.loadingScreen = new LoadingScreen();

            eventListeners.add(EventService.addListener(true, this, ScrapeEvent.class, event -> {
                if (!event.isCompleted()) {
                    this.content.getChildren().remove(this.applicationScreen);
                    if (!this.content.getChildren().contains(this.loadingScreen)) {
                        this.content.getChildren().add(this.loadingScreen);
                    }
                    destroyApplicationScreen();
                }
            }));

            eventListeners.add(EventService.addListener(true, this, JournalInitEvent.class, event -> {

                if (event.isInitialised() && getApplicationScreen() == null) {
                    log.debug("applicationLayout");

//                    Platform.runLater(() -> {
                    try {
                        initApplicationScreen();
                        this.content.getChildren().add(getApplicationScreen());
//                            setupStyling(scene);
                        getApplicationScreen().styleProperty().set("-fx-font-size: " + FontSize.valueOf(PreferencesService.getPreference(PreferenceConstants.TEXTSIZE, "NORMAL")).getSize() + "px");
                        Platform.runLater(() -> {
                            EventService.publish(new ApplicationLifeCycleEvent());
                        });
                    } catch (Throwable t) {
                        log.error("Failed to initialize the UI", t);
                        String supportFile = SupportService.createSupportPackage();
                        showAlert(supportFile, t);
                    }
//                    });
                    log.debug("setupFleetCarrierWatcher");
//                    Platform.runLater(() ->
                    setupFleetCarrierWatcher(APPLICATION_STATE.getPreferredCommander().orElse(null));
                    log.debug("setupSquadronWatcher");
                    setupSquadronWatcher(APPLICATION_STATE.getPreferredCommander().orElse(null));
                    log.debug("setupArxWatcher");
                    setupArxWatcher(APPLICATION_STATE.getPreferredCommander().orElse(null));
//                    );
                    log.debug("loadingScreen");
//                    Platform.runLater(                            () ->
                    this.content.getChildren().remove(this.loadingScreen);
//                    );

                }
            }));
            this.primaryStage = primaryStage;
            primaryStage.setTitle(AppConstants.APP_TITLE);
            addIconsToStage(primaryStage);
            if (OsCheck.isWindows()) {
                if (GraphicsEnvironment.isHeadless()) {
                    log.error("System appears to be running headless. exiting...");
                    exit();
                    System.exit(0);
                    return;
                }
                Image fxImage = new Image(ResourceProvider.getResourceAsStream("nl/edomh/ui/shared/images/application/appicon16.png"));
                java.awt.Image image = SwingFXUtils.fromFXImage(fxImage, null);

                TrayIcon trayIcon = new TrayIcon(image, "EDOMH");
                //unhide stage on doubleclick
                trayIcon.addMouseListener(new MouseListener() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (e.getClickCount() > 1) {
                            Platform.runLater(() -> {
                                log.debug("Tray icon double clicked, showing application");
                                if (FXApplication.this.primaryStage.isShowing()) {
                                    log.debug("isShowing");
                                    FXApplication.this.primaryStage.toFront();
                                } else {
                                    log.debug("show");
                                    FXApplication.this.primaryStage.show();
                                    log.debug("sh " + FXApplication.this.primaryStage.isShowing());
                                }
                            });
                        }
                    }

                    @Override
                    public void mousePressed(MouseEvent e) {

                    }

                    @Override
                    public void mouseReleased(MouseEvent e) {

                    }

                    @Override
                    public void mouseEntered(MouseEvent e) {

                    }

                    @Override
                    public void mouseExited(MouseEvent e) {

                    }
                });
                // Create a popup menu for the tray icon
                PopupMenu trayMenu = new PopupMenu();
                MenuItem exitItem = new MenuItem("Exit");
                exitItem.addActionListener(e -> {
                    Platform.runLater(() -> {
                        exit();
                        System.exit(0);
                    });
                });
                MenuItem showItem = new MenuItem("Show");
                showItem.addActionListener(e -> {
                    Platform.runLater(() -> {
                        if (this.primaryStage.isShowing()) {
                            this.primaryStage.toFront();
                        } else {
                            try {
                                primaryStage.show();
                            } catch (Exception xe) {
                                xe.printStackTrace();
                            }
                        }
                    });
                });
                trayMenu.add(showItem);
                trayMenu.add(exitItem);
                trayIcon.setPopupMenu(trayMenu);
                SystemTray.getSystemTray().add(trayIcon);
            }
            Platform.setImplicitExit(false);
            // Handle minimizing the stage
            primaryStage.setOnCloseRequest(event -> {
                if (OsCheck.isWindows() && PreferencesService.getPreference(PreferenceConstants.MINIMIZE_TO_TRAY, false)) {
                    event.consume(); // Prevent window closing
                    primaryStage.hide(); // Hide application instead
                } else {
                    exit();
                    System.exit(0);
                }
            });
            createApplicationScene();
            setupDeeplinkWatcher();
            setupWatchers();

            setupStyling(scene);
            primaryStage.setScene(scene);

            primaryStage.show();
            resize();
            if (OsCheck.isWindows() && PreferencesService.getPreference(PreferenceConstants.DARK_MODE, Boolean.FALSE)) {
                FXWinUtil.setDarkMode(primaryStage, PreferencesService.getPreference(PreferenceConstants.DARK_MODE, Boolean.FALSE));
            }
            if (PreferencesService.getPreference(PreferenceConstants.ENABLE_AR, false)) {
                if (OsCheck.isWindows()) {
                    ARService.toggle();
                }
            }
        } catch (final Exception ex) {
            String supportFile = "";
            try {
                supportFile = SupportService.createSupportPackage();
            } catch (Exception e) {
                log.error("Failed to create support package", e);
            }
            if (supportFile.isBlank()) {
                Sentry.captureException(ex);
            } else {
                Attachment attachment = new Attachment(supportFile);
                Sentry.captureException(ex, Hint.withAttachment(attachment));
            }
            showAlert(supportFile, ex);
        }
    }

    /**
     * Whenever we add an accelerator to a button or menu item, it gets added to the scene's accelerator map.
     * This will override the behavior to the event system instead. This allows the accelerator to be displayed on the button
     * without actually triggering the button's action, but rather publishing an event that can be handled elsewhere.
     */
    private void configureHotKeys() {
        Map<? extends KeyCombination, ? extends Runnable> keyCodeActions = Map.of(
                new KeyCodeCombination(KeyCode.DELETE), () -> Optional.ofNullable(applicationScreen).ifPresent(applicationScreen -> EventService.publish(new DeleteSelectedItemEvent(applicationScreen.getSelectedTab(), applicationScreen.getSelectedChildTab()))),
                new KeyCodeCombination(KeyCode.C, KeyCombination.CONTROL_DOWN), () -> Optional.ofNullable(applicationScreen).ifPresent(applicationScreen -> EventService.publish(new CopySelectedItemEvent(applicationScreen.getSelectedTab(), applicationScreen.getSelectedChildTab()))),
                new KeyCodeCombination(KeyCode.E, KeyCombination.CONTROL_DOWN), () -> Optional.ofNullable(applicationScreen).ifPresent(applicationScreen -> EventService.publish(new ExportSelectedItemEvent(applicationScreen.getSelectedTab(), applicationScreen.getSelectedChildTab()))),
                new KeyCodeCombination(KeyCode.N, KeyCombination.CONTROL_DOWN), () -> Optional.ofNullable(applicationScreen).ifPresent(applicationScreen -> EventService.publish(new CreateItemEvent(applicationScreen.getSelectedTab(), applicationScreen.getSelectedChildTab()))),
                new KeyCodeCombination(KeyCode.R, KeyCombination.CONTROL_DOWN), () -> Optional.ofNullable(applicationScreen).ifPresent(applicationScreen -> EventService.publish(new ResetSelectedItemEvent(applicationScreen.getSelectedTab(), applicationScreen.getSelectedChildTab()))),
                new KeyCodeCombination(KeyCode.D, KeyCombination.CONTROL_DOWN), () -> Optional.ofNullable(applicationScreen).ifPresent(applicationScreen -> EventService.publish(new CloneSelectedItemEvent(applicationScreen.getSelectedTab(), applicationScreen.getSelectedChildTab()))),
                new KeyCodeCombination(KeyCode.F2), () -> Optional.ofNullable(applicationScreen).ifPresent(applicationScreen -> EventService.publish(new RenameSelectedItemEvent(applicationScreen.getSelectedTab(), applicationScreen.getSelectedChildTab()))),
                new KeyCodeCombination(KeyCode.V, KeyCombination.CONTROL_DOWN), DeeplinkHelper::importFromClipboard);
        //configure all accelerators
        keyCodeActions.forEach(this::addKeyEvent);

        //restore accelerator if it is globally handled
        MapChangeListener<? super KeyCombination, ? super Runnable> mapChangeListener = change -> {
            KeyCombination key = change.getKey();
            if (keyCodeActions.containsKey(key) && change.getValueAdded() != null && !change.getValueAdded().equals(keyCodeActions.get(key))) {
                scene.getAccelerators().put(key, keyCodeActions.get(key));
            }
        };
        scene.getAccelerators().addListener(mapChangeListener);
    }

    private void addKeyEvent(KeyCombination keyCombination, Runnable runnable) {
        scene.getAccelerators().put(keyCombination, () -> Platform.runLater(runnable));
    }

    private void exit() {
        log.debug("Application closing");
        try {
            applicationScreen.destroyTemplate();
            BackupService.createConfigBackup();
            if (subscribe != null) {
                subscribe.dispose();
            }
            DeeplinkHelper.destroy();
            EventService.publish(new TerminateApplicationEvent());
            EventService.shutdown();
//                NativeLibrary.disposeAll();
            APPLICATION_STATE.releaseLock();
            Platform.exit();
        } catch (final Exception ex) {
            //don't care
            log.error(ex.getMessage(), ex);
        }
    }

    private void destroyApplicationScreen() {
        if (getApplicationScreen() != null) {
            log.debug("applicationScreen destroyTemplate");
            getApplicationScreen().destroyTemplate();
        }
        this.applicationScreen = null;
        log.debug("cleanup complete");
    }

    private void initApplicationScreen() {
        this.applicationScreen = new ApplicationScreen();
    }


    private void showAlert(final String supportFile, final Throwable t) {
        final Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setResizable(true);
        alert.getDialogPane().setPrefSize(800, 800);
        Platform.runLater(() -> alert.setResizable(false));
        alert.setTitle("Application Error");
        alert.setHeaderText("Please contact the developer with the following information and include the following generated support file for reproduction purposes:\n" + supportFile);
        final StringWriter stringWriter = new StringWriter();
        final PrintWriter printWriter = new PrintWriter(stringWriter);
        t.printStackTrace(printWriter);
        alert.setContentText(stringWriter.toString());
        alert.showAndWait();
    }

    private void initEventHandling() {
        this.eventListeners.add(EventService.addListener(this, WatchedFolderChangedEvent.class, event -> resetWatchedFolder()));
        this.eventListeners.add(EventService.addListener(this, CommanderSelectedEvent.class, event -> {
//            UserPreferencesService.loadUserPreferences(event.getCommander());
            log.debug("CommanderSelectedEvent " + this.initialized);
            if (this.initialized) {
                reset();
            }
        }));
        this.eventListeners.add(EventService.addListener(this, CommanderAllListedEvent.class, event -> {
            this.initialized = true;
        }));
        this.eventListeners.add(EventService.addListener(this, 0, CommanderAllListedEvent.class, event -> {//highest priority
            ApplicationState.getInstance().getPreferredCommander().ifPresent(UserPreferencesService::loadUserPreferences);
        }));
        this.eventListeners.add(EventService.addListener(this, FontSizeEvent.class, fontSizeEvent -> {
            if (getApplicationScreen() != null) {
                getApplicationScreen().styleProperty().set("-fx-font-size: " + fontSizeEvent.getFontSize() + "px");
            }
            EventService.publish(new AfterFontSizeSetEvent(fontSizeEvent.getFontSize()));
        }));

        this.eventListeners.add(EventService.addListener(this, SaveWishlistEvent.class, event -> {
            final FileChooser fileChooser = new FileChooser();
            //Set extension filter for text files
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("TXT files (*.txt)", "*.txt"));
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files (*.csv)", "*.csv"));
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XLS files (*.xlsx)", "*.xlsx"));
            //Show save file dialog
            final File file = fileChooser.showSaveDialog(this.primaryStage);
            if (file != null) {
                if (fileChooser.getSelectedExtensionFilter().getExtensions().contains("*.txt")) {
                    saveTextToFile(event.getTextSupplier().get(), file);
                } else if (fileChooser.getSelectedExtensionFilter().getExtensions().contains("*.csv")) {
                    saveTextToFile(event.getCsvSupplier().get(), file);
                } else if (fileChooser.getSelectedExtensionFilter().getExtensions().contains("*.xlsx")) {
                    saveXlsToFile(event.getXlsSupplier().get(), file);
                }
            }
        }));
        this.eventListeners.add(EventService.addListener(this, SaveInventoryEvent.class, event -> {
            final FileChooser fileChooser = new FileChooser();
            //Set extension filter for text files
//            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("TXT files (*.txt)", "*.txt"));
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files (*.csv)", "*.csv"));
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XLS files (*.xlsx)", "*.xlsx"));
            //Show save file dialog
            final File file = fileChooser.showSaveDialog(this.primaryStage);
            if (file != null) {
                if (fileChooser.getSelectedExtensionFilter().getExtensions().contains("*.txt")) {
                    saveTextToFile(event.getTextSupplier().get(), file);
                } else if (fileChooser.getSelectedExtensionFilter().getExtensions().contains("*.csv")) {
                    saveTextToFile(event.getCsvSupplier().get(), file);
                } else if (fileChooser.getSelectedExtensionFilter().getExtensions().contains("*.xlsx")) {
                    saveXlsToFile(event.getXlsSupplier().get(), file);
                }
            }
        }));
    }

    private ApplicationScreen getApplicationScreen() {
        return this.applicationScreen;
    }

    private void setupWatchers() {
        this.eventListeners.add(EventService.addListener(true, this, ScrapeEvent.class, event -> {
            if (event.isCompleted()) {
                final File watchedFolder = new File(PreferencesService.getPreference(PreferenceConstants.JOURNAL_FOLDER, OsConstants.getDefaultWatchedFolder()));
                this.timeStampedCargoWatcher = new TimeStampedGameStateWatcher(watchedFolder, file -> FileProcessor.processCargoStateFile(file, JournalEventType.CARGO), AppConstants.CARGO_FILE, true, JournalEventType.CARGO);
                this.timeStampedShipLockerWatcher = new TimeStampedGameStateWatcher(watchedFolder, file -> FileProcessor.processCargoStateFile(file, JournalEventType.SHIPLOCKER), AppConstants.SHIPLOCKER_FILE, true, JournalEventType.SHIPLOCKER);
                this.timeStampedBackPackWatcher = new TimeStampedGameStateWatcher(watchedFolder, file -> FileProcessor.processCargoStateFile(file, JournalEventType.BACKPACK), AppConstants.BACKPACK_FILE, true, JournalEventType.BACKPACK);
                this.journalWatcher.watch(watchedFolder, FileProcessor::processJournal, FileProcessor::resetAndProcessJournal);
                this.statusWatcher = new StateFileWatcher(watchedFolder, FileProcessor::processStatusFile, AppConstants.STATUS_FILE);
                this.shipyardWatcher = new TimeStampedGameStateWatcher(watchedFolder, FileProcessor::processOtherStateFile, AppConstants.SHIPYARD_FILE, true, JournalEventType.SHIPYARD);
                this.outfittingWatcher = new TimeStampedGameStateWatcher(watchedFolder, FileProcessor::processOtherStateFile, AppConstants.OUTFITTING_FILE, true, JournalEventType.OUTFITTING);
                this.marketWatcher = new TimeStampedGameStateWatcher(watchedFolder, FileProcessor::processOtherStateFile, AppConstants.MARKET_FILE, true, JournalEventType.MARKET);
                this.navrouteWatcher = new TimeStampedGameStateWatcher(watchedFolder, FileProcessor::processOtherStateFile, AppConstants.NAVROUTE_FILE, true, JournalEventType.NAVROUTE);
                this.modulesinfoWatcher = new TimeStampedGameStateWatcher(watchedFolder, FileProcessor::processOtherStateFile, AppConstants.MODULESINFO_FILE, true, JournalEventType.MODULEINFO);
                this.fcMaterialsWatcher = new TimeStampedGameStateWatcher(watchedFolder, FileProcessor::processOtherStateFile, AppConstants.FCMATERIALS_FILE, true, JournalEventType.FCMATERIALS);
            }
        }));
        setupStorageWatchers();
    }

    private void setupStorageWatchers() {
        loadCommanders();
        //run scraper, then continue
        JournalScraper.scrape();
    }

    private void loadCommanders() {
        final File watchedFolder = new File(PreferencesService.getPreference(PreferenceConstants.JOURNAL_FOLDER, OsConstants.getDefaultWatchedFolder()));
        this.commanderWatcher.watch(watchedFolder);
    }

    private void setupFleetCarrierWatcher(final Commander commander) {

        if (this.fleetCarrierWatcher != null) {
            this.fleetCarrierWatcher.stop();
        }
        if (commander != null) {
            final String pathname = commander.getCommanderFolder();
            final File watchedFolderFleetCarrier = new File(pathname);
            if (!watchedFolderFleetCarrier.exists()) {
                watchedFolderFleetCarrier.mkdirs();
            }

            this.fleetCarrierWatcher = new GameStateWatcher();
            ApplicationState.getInstance().getFcMaterials().set(false);
            this.fleetCarrierWatcher.watch(watchedFolderFleetCarrier, file -> {
                if (CAPIService.getInstance().getActive().get()) {
                    FileProcessor.processCapiFleetCarrierFile(file, JournalEventType.CAPIFLEETCARRIER);
                }
            }, AppConstants.FLEETCARRIER_FILE, false, 1000, JournalEventType.CAPIFLEETCARRIER);
        }

    }

    private void setupSquadronWatcher(final Commander commander) {

        if (this.squadronWatcher != null) {
            this.squadronWatcher.stop();
        }
        if (commander != null) {
            final String pathname = commander.getCommanderFolder();
            final File watchedFolderSquadron = new File(pathname);
            if (!watchedFolderSquadron.exists()) {
                watchedFolderSquadron.mkdirs();
            }

            this.squadronWatcher = new GameStateWatcher();
            ApplicationState.getInstance().getSquadronCarrierMaterials().set(false);
            this.squadronWatcher.watch(watchedFolderSquadron, file -> {
                if (CAPIService.getInstance().getActive().get()) {
                    FileProcessor.processCapiSquadronFile(file, JournalEventType.CAPISQUADRON);
                }
            }, AppConstants.SQUADRON_FILE, false, 1000, JournalEventType.CAPISQUADRON);
        }

    }

    private void setupArxWatcher(final Commander commander) {

        if (this.arxWatcher != null) {
            this.arxWatcher.stop();
        }
        if (commander != null) {
            final String pathname = commander.getCommanderFolder();
            final File watchedFolderArx = new File(pathname);
            if (!watchedFolderArx.exists()) {
                watchedFolderArx.mkdirs();
            }

            this.arxWatcher = new GameStateWatcher();
            ApplicationState.getInstance().getArx().set(false);
            this.arxWatcher.watch(watchedFolderArx, file -> {
                if (CAPIService.getInstance().getActive().get()) {
                    FileProcessor.processCapiArxFile(file, JournalEventType.CAPIARX);
                }
            }, AppConstants.ARX_FILE, false, 1000, JournalEventType.CAPIARX);
        }

    }

    private void setupDeeplinkWatcher() {

        this.deeplinkReference.set(EventService.addListener(this, CommanderAllListedEvent.class, event -> {

            final File deeplinkWatchedFolder = new File(OsConstants.getDeeplinkFolder());

            this.deeplinkWatcher.watch(deeplinkWatchedFolder, deeplinkConsumer, AppConstants.DEEPLINK_FILE);
            EventService.removeListener(this.deeplinkReference.get());

        }));

    }

    /**
     * The application is a little bit off after restoring, this method restores the original width and height after
     * the application has become visible and starts listening for changes.
     */
    private void resize(){
        eventListeners.add(EventService.addStaticListener(TerminateApplicationEvent.class, _ -> {
            SCHEDULED_EXECUTOR.shutdownNow();
        }));

        SCHEDULED_EXECUTOR.schedule(() -> {
            Platform.runLater(() -> {
                this.primaryStage.xProperty().addListener((observable, oldValue, newValue) -> setPreferenceIfNotMaximized(this.primaryStage, PreferenceConstants.APP_X, (Double) newValue));
                this.primaryStage.yProperty().addListener((observable, oldValue, newValue) -> setPreferenceIfNotMaximized(this.primaryStage, PreferenceConstants.APP_Y, (Double) newValue));
                this.primaryStage.widthProperty().addListener((observable, oldValue, newValue) -> setPreferenceIfNotMaximized(this.primaryStage, PreferenceConstants.APP_WIDTH, Math.max((Double) newValue, 175.0D)));
                this.primaryStage.heightProperty().addListener((observable, oldValue, newValue) -> setPreferenceIfNotMaximized(this.primaryStage, PreferenceConstants.APP_HEIGHT, Math.max((Double) newValue, 175.0D)));
                final double appWidth = PreferencesService.getPreference(PreferenceConstants.APP_WIDTH, 800D);
                final double appHeight = PreferencesService.getPreference(PreferenceConstants.APP_HEIGHT, 600D);

                this.primaryStage.setWidth(appWidth);
                this.primaryStage.setHeight(appHeight);

            });
        }, 1000, TimeUnit.MILLISECONDS);
        SCHEDULED_EXECUTOR.schedule(() -> {
            Platform.runLater(() -> {
                this.primaryStage.maximizedProperty().addListener((observable, oldValue, newValue) -> PreferencesService.setPreference(PreferenceConstants.APP_MAXIMIZED, newValue));
                Boolean appMaximized = PreferencesService.getPreference(PreferenceConstants.APP_MAXIMIZED, Boolean.FALSE);
                this.primaryStage.setMaximized(appMaximized);
            });
        }, 1250, TimeUnit.MILLISECONDS);
    }

    private Scene createApplicationScene() {
        content = new StackPane(/*this.applicationLayout,*/ this.loadingScreen);
        content.getStyleClass().add("app");
        final double appX = PreferencesService.getPreference(PreferenceConstants.APP_X, 0D);
        final double appY = PreferencesService.getPreference(PreferenceConstants.APP_Y, 0D);
        final double appWidth = PreferencesService.getPreference(PreferenceConstants.APP_WIDTH, 800D);
        final double appHeight = PreferencesService.getPreference(PreferenceConstants.APP_HEIGHT, 600D);

        Point2D position = computeRestoredPosition(appX, appY);
        this.primaryStage.setX(position.getX());
        this.primaryStage.setY(position.getY());

        scene = new Scene(content, appWidth, appHeight);

        // configureHotKeys() must be done before initApplicationScreen()
        configureHotKeys();
        return scene;
    }

    private Point2D computeRestoredPosition(final double x, final double y) {
        for (final Screen screen : Screen.getScreens()) {
            Rectangle2D screenVisualBounds = screen.getVisualBounds();
            final Rectangle2D visualBounds = new Rectangle2D(screenVisualBounds.getMinX() -8D,screenVisualBounds.getMinY() -8D,screenVisualBounds.getWidth() +8D,screenVisualBounds.getHeight()+8D);
            log.info("screen " + screen.hashCode() + " visualBounds: " + visualBounds.toString() + " is on screen: " + visualBounds.contains(x, y));
            if (visualBounds.contains(x, y)) {
                return new Point2D(x, y);
            }
        }
        final Rectangle2D primaryVisualBounds = Screen.getPrimary().getVisualBounds();
        return new Point2D(primaryVisualBounds.getMinX(), primaryVisualBounds.getMinY());
    }

    private void setupStyling(final Scene scene) {
        if (getApplicationScreen() != null) {
            getApplicationScreen().styleProperty().set("-fx-font-size: " + FontSize.valueOf(PreferencesService.getPreference(PreferenceConstants.TEXTSIZE, "NORMAL")).getSize() + "px");
        }
        final JMetro jMetro = new JMetro(Style.DARK);
        jMetro.setScene(scene);
        try {
//            log.error("Load controlsfx notifications css");
            String stylesheetUrl = getControlsFxNotificationsCssUrl();
            scene.getStylesheets().add(stylesheetUrl);
//            log.error("Loaded controlsfx notifications css");
        } catch (Exception e) {
            log.error("Failed to load controlsfx notifications css", e);
        }
        if (VersionService.isDev()) {//dev mode for hotswap css
            try {
                final String currentWorkingDirectory = new File(".").getCanonicalPath();
                final File mainCss = new File(currentWorkingDirectory + "/src/main/resources/css/compiled/main.css");
                final File colorblindCss = new File(currentWorkingDirectory + "/src/main/resources/css/compiled/colorblind.css");

                switch (StyleSheet.valueOf(PreferencesService.getPreference(PreferenceConstants.STYLESHEET, "DEFAULT"))) {
                    case DEFAULT -> scene.getStylesheets().add(mainCss.toURI().toURL().toExternalForm());
                    case COLORBLIND -> scene.getStylesheets().add(colorblindCss.toURI().toURL().toExternalForm());
                }

                AtomicReference<FileListener> fileListenerRef = new AtomicReference<>();
                subscribe = Observable.<String>create(emitter -> {
                            fileListenerRef.set(new FileListener() {
                                @Override
                                public void onCreated(FileEvent event) {

                                }

                                @Override
                                public void onModified(FileEvent event) {
                                    var pathToCss = "";
                                    try {
                                        pathToCss = event.getFile().toURI().toURL().toExternalForm();//compiledCss.toURI().toURL().toExternalForm();
                                    } catch (final IOException e) {
                                        log.error("Error loading modified css", e);
                                    }
                                    emitter.onNext(pathToCss);
                                }

                                @Override
                                public void onDeleted(FileEvent event) {

                                }
                            });
                        })
                        .debounce(100, TimeUnit.MILLISECONDS)
                        .observeOn(Schedulers.io())
                        .subscribe(cssFile -> Platform.runLater(() -> {
                            log.info("reloading stylesheet {}", cssFile);
                            try {
                                scene.getStylesheets().remove(mainCss.toURI().toURL().toExternalForm());
                                scene.getStylesheets().remove(colorblindCss.toURI().toURL().toExternalForm());
                            } catch (final IOException e) {
                                log.error("Error loading modified css", e);
                            }
                            log.info("reloaded stylesheet {}", cssFile);
                            scene.getStylesheets().add(cssFile);
                        }));
                FileService.subscribe(currentWorkingDirectory + "/src/main/resources/css/compiled", false, fileListenerRef.get());
            } catch (final IOException e) {
                log.error("Error loading stylesheet", e);
            }
        } else {
            scene.getStylesheets().add(getClass().getResource(StyleSheet.valueOf(PreferencesService.getPreference(PreferenceConstants.STYLESHEET, "DEFAULT")).getStyleSheet()).toExternalForm());
//            scene.getStylesheets().add(getClass().getResource("/notificationpopup.css").toExternalForm());
        }
        addCustomCss(scene);
    }

    private static String getControlsFxNotificationsCssUrl() throws ClassNotFoundException, NoSuchMethodException, IllegalAccessException, InvocationTargetException {
        SegmentedBar<SegmentedBar.Segment> source = new SegmentedBar<>();
        Class<?> c = Class.forName("org.controlsfx.control.ControlsFXControl");
        Method method = c.getDeclaredMethod("getUserAgentStylesheet", Class.class, String.class);
        method.setAccessible(true);
        String stylesheetUrl = (String) method.invoke(source, Notifications.class, "notificationpopup.css");
        return stylesheetUrl;
    }

    @SuppressWarnings("java:S899")
    private void addCustomCss(final Scene scene) {
        final File customCss = new File(OsConstants.getCustomCss());
        if (customCss.exists()) {
            importCustomCss(scene, customCss);
        }
    }

    private void urlSchemePopup() {
        final boolean urlSchemeAsked = PreferencesService.getPreference(PreferenceConstants.URL_SCHEME, false).equals(true);
        if (!urlSchemeAsked) {
            final Stage urlSchemeStage = new Stage();
            addIconsToStage(urlSchemeStage);

            final Scene urlSchemeScene = new Scene(new URLSchemeDialog(urlSchemeStage), 640, 175);
            urlSchemeStage.initModality(Modality.APPLICATION_MODAL);
            final JMetro jMetro = new JMetro(Style.DARK);
            jMetro.setScene(urlSchemeScene);
            urlSchemeScene.getStylesheets().add(getClass().getResource(StyleSheet.valueOf(PreferencesService.getPreference(PreferenceConstants.STYLESHEET, "DEFAULT")).getStyleSheet()).toExternalForm());
            urlSchemeStage.setScene(urlSchemeScene);
            urlSchemeStage.titleProperty().set("Register url scheme");
            urlSchemeStage.showAndWait();
        }
    }

    private void eddnPopup() {
        final boolean urlSchemeAsked = PreferencesService.getPreference(PreferenceConstants.EDDN_ASKED, false).equals(true);
        if (!urlSchemeAsked) {
            final Stage eddnStage = new Stage();
            addIconsToStage(eddnStage);
            final Scene eddnScene = new Scene(new EDDNDialog(eddnStage), 640, 175);
            eddnStage.initModality(Modality.APPLICATION_MODAL);
            final JMetro jMetro = new JMetro(Style.DARK);
            jMetro.setScene(eddnScene);
            eddnScene.getStylesheets().add(getClass().getResource(StyleSheet.valueOf(PreferencesService.getPreference(PreferenceConstants.STYLESHEET, "DEFAULT")).getStyleSheet()).toExternalForm());
            eddnStage.setScene(eddnScene);
            eddnStage.titleProperty().set("EDDN Support");
            eddnStage.showAndWait();
        }
    }

    private static void addIconsToStage(Stage stage) {
        for (int res : new int[]{16, 32, 48, 64, 128, 256, 512}) {
            stage.getIcons().add(new Image(ResourceProvider.getResourceAsStream("nl/edomh/ui/shared/images/application/appicon" + res + ".png")));
        }
    }

    private void versionPopup() {
        if (!VersionService.isBeta()) {
            final String buildVersion = VersionService.getBuildVersion();
            String latestVersion = "";
            try {
                latestVersion = VersionService.getLatestVersion();
            } catch (final IOException e) {
                log.error("Error retrieving latest version", e);
            }

            if (!VersionService.isDev() && !buildVersion.equals(latestVersion) && !latestVersion.isBlank()) {
                final Stage versionStage = new Stage();
                addIconsToStage(versionStage);

                final Scene versionScene = new Scene(new VersionDialog(versionStage), 640, 175);
                versionStage.initModality(Modality.APPLICATION_MODAL);
                final JMetro jMetro = new JMetro(Style.DARK);
                jMetro.setScene(versionScene);
                versionScene.getStylesheets().add(getClass().getResource(StyleSheet.valueOf(PreferencesService.getPreference(PreferenceConstants.STYLESHEET, "DEFAULT")).getStyleSheet()).toExternalForm());
                versionStage.setScene(versionScene);
                versionStage.titleProperty().set("New version");
                versionStage.setAlwaysOnTop(true);
                versionStage.showAndWait();
            }
        }
    }

    private void whatsnewPopup() {
        final boolean whatsNewSeen = PreferencesService.getPreference(PreferenceConstants.WHATS_NEW_VERSION, "").equals(PreferencesService.getPreference(PreferenceConstants.APP_SETTINGS_VERSION, "0"));
        boolean acceptedPrivacyPolicy = PreferencesService.getPreference(PreferenceConstants.POLICY_ACCEPT_VERSION, "").equals(StartDialog.POLICY_LEVEL_REQUIRED);
        boolean acceptedEula = PreferencesService.getPreference(PreferenceConstants.EULA_ACCEPT_VERSION, "").equals(StartDialog.EULA_LEVEL_REQUIRED);
        if (!whatsNewSeen || !acceptedPrivacyPolicy || !acceptedEula) {
            final Stage policyStage = new Stage();

            final Scene policyScene = new Scene(new StartDialog(policyStage), 640, 720);
            addIconsToStage(policyStage);
            policyStage.initModality(Modality.APPLICATION_MODAL);
            final JMetro jMetro = new JMetro(Style.DARK);
            jMetro.setScene(policyScene);
            policyScene.getStylesheets().add(getClass().getResource(StyleSheet.valueOf(PreferencesService.getPreference(PreferenceConstants.STYLESHEET, "DEFAULT")).getStyleSheet()).toExternalForm());
            policyStage.setScene(policyScene);
            policyStage.titleProperty().set("What's new, privacy policy & EULA");
            policyStage.setAlwaysOnTop(true);
            policyStage.showAndWait();
            acceptedPrivacyPolicy = PreferencesService.getPreference(PreferenceConstants.POLICY_ACCEPT_VERSION, "").equals(StartDialog.POLICY_LEVEL_REQUIRED);
            acceptedEula = PreferencesService.getPreference(PreferenceConstants.EULA_ACCEPT_VERSION, "").equals(StartDialog.EULA_LEVEL_REQUIRED);
            if (!acceptedPrivacyPolicy || !acceptedEula) {
                System.exit(0);
            }
        }
    }

    private void importCustomCss(final Scene scene, final File customCss) {
        try {
            scene.getStylesheets().add(customCss.toURI().toURL().toExternalForm());
        } catch (final IOException e) {
            log.error("Error loading stylesheet", e);
        }
    }

    private void resetWatchedFolder() {
        APPLICATION_STATE.resetCommanders();
        EventService.publish(new CommanderResetEvent());
        reset();
    }

    private void reset() {
//        Semaphore semaphore = new Semaphore(0);
        EventService.publish(new ScrapeEvent(false));
//        log.debug("JournalInitEvent false");
//        Platform.runLater(semaphore::release);
//        try {
//            semaphore.acquire();
//        } catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        }
        log.debug("resetting");
        APPLICATION_STATE.resetEngineerStates();
        APPLICATION_STATE.resetPowerplay();
        APPLICATION_STATE.resetRanks();
        StorageService.resetShipLockerCounts();
        StorageService.resetBackPackCounts();
        StorageService.resetFleetCarrierCounts();
        StorageService.resetSquadronCarrierCounts();
        StorageService.resetSrvCounts();
        StorageService.resetCurrencyCounts();
        StorageService.resetHorizonsMaterialCounts();
        StorageService.resetHorizonsCommodityCounts();
        if (this.fleetCarrierWatcher != null) {
            this.fleetCarrierWatcher.stop();
        }
        if (this.squadronWatcher != null) {
            this.squadronWatcher.stop();
        }
        this.timeStampedCargoWatcher.stop();
        this.timeStampedShipLockerWatcher.stop();
        this.timeStampedBackPackWatcher.stop();
        this.commanderWatcher.stop();
        this.journalWatcher.stop();
        this.deeplinkWatcher.stop();
        this.statusWatcher.stop();

        this.shipyardWatcher.stop();
        this.outfittingWatcher.stop();
        this.marketWatcher.stop();
        this.navrouteWatcher.stop();
        this.modulesinfoWatcher.stop();
        this.fcMaterialsWatcher.stop();
        setupDeeplinkWatcher();
        setupStorageWatchers();
    }

    private void setPreferenceIfNotMaximized(final Stage primaryStage, final String setting, final Double value) {
        SCHEDULED_EXECUTOR.schedule(() -> {
            if (!primaryStage.isMaximized()) {
                PreferencesService.setPreference(setting, value);
            }
        }, 100, TimeUnit.MILLISECONDS);
    }

    private void saveTextToFile(final String content, final File file) {
        try {
            final PrintWriter writer;
            writer = new PrintWriter(file);
            writer.println(content);
            writer.close();
        } catch (final IOException ex) {
            log.error("Failed to write to file");
        }
    }

    private void saveXlsToFile(final XSSFWorkbook workbook, final File file) {
        try (final FileOutputStream fileOutputStream = new FileOutputStream(file)) {
            workbook.write(fileOutputStream);
        } catch (final IOException ex) {
            log.error("Failed to write to file");
        }
    }

    static void launchFx(final String[] args) {
        Locale.setDefault(Locale.ENGLISH);
        final ApplicationLocale applicationLocale = ApplicationLocale.valueOf(PreferencesService.getPreference(PreferenceConstants.LANGUAGE, "ENGLISH"));
        LocaleService.setCurrentLocale(applicationLocale.getLocale());
        launch(args);
    }
}
