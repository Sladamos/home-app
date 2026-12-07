package com.sladamos.launcher;

import com.sladamos.HomeApp;
import com.sladamos.launcher.module.LoadedModules;
import com.sladamos.launcher.module.ModuleLoader;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.module.ModuleShelf;
import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.AppVersionReader;
import java.net.InetAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.DefaultResourceLoader;

public class SpringApplicationStarter implements ApplicationStarter {

    private static final List<Integer> PREFERRED_PORTS = List.of(80, 41810);
    private static final int DESKTOP_CONNECTIONS = 3;
    private static final String INSTALLED_APPLICATION = "jpackage.app-path";
    private static final String INSTALLED_VERSION = "jpackage.app-version";
    private static final String BUNDLED_MODULES = "app/modules";
    private static final Map<String, String> DEVELOPER_TOOLS_OFF = Map.of(
            "spring.h2.console.enabled", "false",
            "springdoc.api-docs.enabled", "false",
            "springdoc.swagger-ui.enabled", "false");

    private final String[] arguments;
    private final HomeAppFolder homeAppFolder;
    private final PortChoice portChoice = new PortChoice(InetAddress.getLoopbackAddress());

    public SpringApplicationStarter(String[] arguments, HomeAppFolder homeAppFolder) {
        this.arguments = arguments;
        this.homeAppFolder = homeAppFolder;
    }

    @Override
    public RunningApplication start() {
        int port = portChoice.choose(PREFERRED_PORTS);
        DEVELOPER_TOOLS_OFF.forEach(System::setProperty);
        LoadedModules loadedModules = loadModules();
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
        ConfigurableApplicationContext context = application.run(arguments);
        return new SpringRunningApplication(context);
    }

    private LoadedModules loadModules() {
        ModuleShelf moduleShelf = new ModuleShelf(modulePlaces());
        String installedVersion = System.getProperty(INSTALLED_VERSION, "");
        Optional<AppVersion> coreVersion = new AppVersionReader().read(installedVersion);
        List<ModulePackage> modulePackages = moduleShelf.modulesFor(coreVersion);
        ModuleLoader moduleLoader = new ModuleLoader(HomeApp.class.getClassLoader());
        return moduleLoader.load(modulePackages);
    }

    private List<Path> modulePlaces() {
        List<Path> places = new ArrayList<>();
        String installedApplication = System.getProperty(INSTALLED_APPLICATION, "");
        if (!installedApplication.isBlank()) {
            Path applicationFolder =
                    Path.of(installedApplication).toAbsolutePath().getParent();
            places.add(applicationFolder.resolve(BUNDLED_MODULES));
        }
        places.add(homeAppFolder.modulesFolder());
        return places;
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
