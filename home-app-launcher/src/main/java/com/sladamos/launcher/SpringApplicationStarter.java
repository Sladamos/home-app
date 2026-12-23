package com.sladamos.launcher;

import com.sladamos.HomeApp;
import com.sladamos.launcher.module.LoadedModules;
import com.sladamos.launcher.module.ModuleCulprit;
import com.sladamos.launcher.module.ModuleFailedException;
import com.sladamos.launcher.module.ModuleLoader;
import com.sladamos.launcher.module.ModulePackage;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.DefaultResourceLoader;

public class SpringApplicationStarter implements ModuleStarter {

    private static final List<Integer> PREFERRED_PORTS = List.of(80, 41810);
    private static final int DESKTOP_CONNECTIONS = 3;
    private static final Map<String, String> DEVELOPER_TOOLS_OFF = Map.of(
            "spring.h2.console.enabled", "false",
            "springdoc.api-docs.enabled", "false",
            "springdoc.swagger-ui.enabled", "false");

    private static final Logger log = LoggerFactory.getLogger(SpringApplicationStarter.class);

    private final StartSettings startSettings;
    private final HomeAppFolder homeAppFolder;
    private final PortChoice portChoice = new PortChoice(InetAddress.getLoopbackAddress());

    public SpringApplicationStarter(StartSettings startSettings) {
        this.startSettings = startSettings;
        this.homeAppFolder = startSettings.homeAppFolder();
    }

    @Override
    public RunningApplication start(List<ModulePackage> modulePackages) {
        ModuleLoader moduleLoader = new ModuleLoader(HomeApp.class.getClassLoader());
        LoadedModules loadedModules = moduleLoader.load(modulePackages);
        try {
            return startWith(loadedModules);
        } catch (RuntimeException failure) {
            ModuleCulprit moduleCulprit = new ModuleCulprit(loadedModules);
            Optional<ModulePackage> brokenModule = moduleCulprit.find(failure);
            closeAfterFailure(loadedModules);
            throw brokenModule
                    .<RuntimeException>map(broken -> new ModuleFailedException(broken, failure))
                    .orElse(failure);
        }
    }

    private RunningApplication startWith(LoadedModules loadedModules) {
        int port = portChoice.choose(PREFERRED_PORTS);
        DEVELOPER_TOOLS_OFF.forEach(System::setProperty);
        Thread.currentThread().setContextClassLoader(loadedModules.classLoader());
        DefaultResourceLoader moduleResources = new DefaultResourceLoader(loadedModules.classLoader());
        SpringApplication application = new SpringApplication(moduleResources, HomeApp.class);
        application.setHeadless(false);
        RunMarker runMarker = new RunMarker(homeAppFolder.runMarkerFile());
        CrashReports crashReports = new CrashReports(crashReportFolders(), homeAppFolder.crashFolder());
        application.addListeners(
                new HomeAppBooksFolderMove(homeAppFolder),
                new PersistentDatabaseCheck(),
                new PreviousRunCheck(runMarker, crashReports),
                new CleanExitMark(runMarker));
        application.setDefaultProperties(desktopProperties(port, loadedModules));
        String[] arguments = startSettings.arguments().toArray(String[]::new);
        ConfigurableApplicationContext context = application.run(arguments);
        return new SpringRunningApplication(context);
    }

    private void closeAfterFailure(LoadedModules loadedModules) {
        try {
            loadedModules.close();
        } catch (IOException exception) {
            log.warn("Could not close the modules of the failed start", exception);
        }
    }

    private List<Path> crashReportFolders() {
        Path temporaryFolder = Path.of(System.getProperty("java.io.tmpdir"));
        Path workingFolder = Path.of(System.getProperty("user.dir"));
        return List.of(temporaryFolder, workingFolder);
    }

    private Map<String, Object> desktopProperties(int port, LoadedModules loadedModules) {
        String loopbackAddress = InetAddress.getLoopbackAddress().getHostAddress();
        return Map.of(
                "server.port",
                port,
                "server.address",
                loopbackAddress,
                "spring.profiles.default",
                "local",
                "spring.datasource.hikari.maximum-pool-size",
                DESKTOP_CONNECTIONS,
                "spring.datasource.hikari.minimum-idle",
                1,
                "home-app.web.locations",
                String.join(",", loadedModules.webLocations()));
    }
}
