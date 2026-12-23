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

import com.sun.jna.platform.win32.Advapi32;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinNT;
import com.sun.jna.ptr.IntByReference;
import io.sentry.Attachment;
import io.sentry.Hint;
import io.sentry.Sentry;
import io.sentry.SentryEvent;
import io.sentry.protocol.OperatingSystem;
import jakarta.persistence.PersistenceException;
import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.ResourceProvider;
import nl.edomh.core.constants.OsConstants;
import nl.edomh.core.domain.ApplicationState;
import nl.edomh.core.helper.OsCheck;
import nl.edomh.core.service.RegistryService;
import nl.edomh.core.service.Secrets;
import nl.edomh.core.service.SupportService;
import nl.edomh.core.service.VersionService;
import nl.edomh.ui.shared.Shared;
import nl.jixxed.eliteodysseymaterials.helper.DesktopDeeplinkHandler;

import java.awt.*;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class Main {
    private static final ApplicationState APPLICATION_STATE = ApplicationState.getInstance();
    private static Instant lastSentTime = Instant.MIN;

    public static void main(final String[] args) {
        ResourceProvider.add(name -> Main.class.getResourceAsStream("/" + name));
        Shared.init();
        configurePaths();
        //check if running as admin
        if (OsCheck.isWindows() && isRunningAsAdmin() && RegistryService.isUACEnabled()) {
            log.error("This application should not be started with elevated privileges. Please restart the app without elevated privileges.");
            AdminError.launchFx(args);
        } else {
            DesktopDeeplinkHandler.register(Main::handleDeeplink);

            //handle deeplinks
            if (args.length > 0 && args[0].startsWith("edomh://")) {
                handleDeeplink(args[0]);
            }

            //exit if app is already running
            if (APPLICATION_STATE.isLocked()) {
                System.exit(0);
            }
            log.info("launching app with java version: " + getVersion());
            if (Secrets.getOrDefault("sentry.dsn", "missing").equals("missing")) {
                log.error("Sentry DSN is not set. Please set the DSN.");
            } else {
                Sentry.init(options -> {
                    final String buildVersion = getBuildVersion();
                    options.setDsn(Secrets.getOrDefault("sentry.dsn", "localhost"));
                    options.setEnvironment(getEnvironment(buildVersion));
                    options.setRelease("edomh-app@" + buildVersion);
                    options.setEnabled(!VersionService.isDev());
                    options.setBeforeSend((event, hint) -> {
                        if (!VersionService.isLatestVersion()) {
                            return null;  // Returning null prevents the event from being sent to Sentry
                        }
                        if (Duration.between(lastSentTime, Instant.now()).getSeconds() < 30) {
                            return null;  // Throttle if less than 30 seconds have passed
                        }
                        if (excluded(event, hint)){
                            return null;
                        }
                        lastSentTime = Instant.now();
                        String supportFile = "";
                        try {
                            supportFile = SupportService.createSupportPackage();
                        } catch (Exception e) {
                            log.error("Failed to create support package", e);
                        }
                        if (!supportFile.isBlank()) {
                            Attachment attachment = new Attachment(supportFile);
                            hint.addAttachment(attachment);
                        }
                        OperatingSystem os = new OperatingSystem();
                        os.setName(System.getProperty("os.name"));
                        os.setVersion(System.getProperty("os.version"));
                        os.setBuild(System.getProperty("os.arch"));
                        event.getContexts().setOperatingSystem(os);
                        if (APPLICATION_STATE.getFileheader() != null) {
                            event.setTag("game.version", APPLICATION_STATE.getFileheader().getGameversion());
                            event.setTag("game.build", APPLICATION_STATE.getFileheader().getBuild());
                            event.setTag("game.language", APPLICATION_STATE.getFileheader().getLanguage());
                            event.setTag("game.odyssey", String.valueOf(APPLICATION_STATE.getFileheader().getOdyssey()));
                        }
                        return event;
                    });
                });
            }
            FXApplication.launchFx(args);
        }
    }
    private static final Map<Class<? extends Throwable>, Integer> ERROR_CAP = new HashMap<>();
    private static boolean excluded(SentryEvent event, Hint hint) {
        if(event.getThrowable() instanceof AWTError){
            Integer errorCap = ERROR_CAP.getOrDefault(AWTError.class, 0);
            ERROR_CAP.put(AWTError.class, errorCap < 1000 ? errorCap + 1 : errorCap);
            return errorCap < 1;
        }
        if(event.getThrowable() instanceof PersistenceException){
            Integer errorCap = ERROR_CAP.getOrDefault(AWTError.class, 0);
            ERROR_CAP.put(AWTError.class, errorCap < 1000 ? errorCap + 1 : errorCap);
            return errorCap < 2;
        }
        if(event.getThrowable() instanceof OutOfMemoryError){
            Integer errorCap = ERROR_CAP.getOrDefault(AWTError.class, 0);
            ERROR_CAP.put(AWTError.class, errorCap < 1000 ? errorCap + 1 : errorCap);
            return errorCap < 1;
        }
        if(event.getThrowable() instanceof IllegalArgumentException){
            Integer errorCap = ERROR_CAP.getOrDefault(AWTError.class, 0);
            ERROR_CAP.put(AWTError.class, errorCap < 1000 ? errorCap + 1 : errorCap);
            return errorCap < 3;
        }
        if(event.getThrowable() instanceof NullPointerException){
            Integer errorCap = ERROR_CAP.getOrDefault(AWTError.class, 0);
            ERROR_CAP.put(AWTError.class, errorCap < 1000 ? errorCap + 1 : errorCap);
            return errorCap < 3;
        }

        Integer errorCap = ERROR_CAP.getOrDefault(Exception.class, 0);
        ERROR_CAP.put(Exception.class, errorCap < 1000 ? errorCap + 1 : errorCap);
        return errorCap < 5;
    }

    private static void configurePaths() {
        String javafxCachedir = "javafx-cache-program";
        String dir;
        if (OsCheck.isLinux()) {
            String userHome = System.getProperty("user.home");
            dir = userHome + "/.ed-odyssey-materials-helper/";
        } else if (OsCheck.isWindows()) {
            final String binDir = Paths.get(ProcessHandle.current().info().command().orElseThrow(IllegalArgumentException::new)).getParent().toString();
            dir = binDir.trim().replace("\"", "") + "\\";
        } else {
            dir = "";
        }
        System.setProperty("javafx.cachedir", dir + javafxCachedir);
    }

    private static String getEnvironment(String buildVersion) {
        if (buildVersion.equals("dev")) {
            return "Development";
        } else if (buildVersion.contains("beta")) {
            return "Beta";
        } else {
            return "Production";
        }
    }

    public static String getBuildVersion() {
        return VersionService.getBuildVersion();
    }

    private static synchronized void handleDeeplink(final String arg) {
        try (final OutputStream output = new FileOutputStream(OsConstants.getDeeplink() + ".tmp")) {
            output.write(arg.getBytes(StandardCharsets.UTF_8));
        } catch (final IOException e) {
            log.error("Error creating create deeplink tmp file", e);
        }
        try {
            Files.move(Path.of(OsConstants.getDeeplink() + ".tmp"), Path.of(OsConstants.getDeeplink()), StandardCopyOption.REPLACE_EXISTING);
        } catch (final IOException e) {
            log.error("Error moving deeplink tmp file", e);
        }
    }

    private static int getVersion() {
        String version = System.getProperty("java.version");
        if (version.startsWith("1.")) {
            version = version.substring(2, 3);
        } else {
            final int dot = version.indexOf(".");
            if (dot != -1) {
                version = version.substring(0, dot);
            }
        }
        return Integer.parseInt(version);
    }

    public static boolean isRunningAsAdmin() {
        WinNT.HANDLEByReference hToken = new WinNT.HANDLEByReference();
        boolean isAdmin = false;

        // Open the access token of the current process
        if (Advapi32.INSTANCE.OpenProcessToken(Kernel32.INSTANCE.GetCurrentProcess(),
                WinNT.TOKEN_QUERY, hToken)) {

            // Query the token elevation
            WinNT.TOKEN_ELEVATION elevation = new WinNT.TOKEN_ELEVATION();
            IntByReference returnLength = new IntByReference();

            boolean result = Advapi32.INSTANCE.GetTokenInformation(hToken.getValue(),
                    WinNT.TOKEN_INFORMATION_CLASS.TokenElevation, elevation,
                    elevation.size(), returnLength);

            if (result) {
                elevation.read();
                isAdmin = elevation.TokenIsElevated != 0;
            }

            Kernel32.INSTANCE.CloseHandle(hToken.getValue());
        }

        return isAdmin;
    }

}
