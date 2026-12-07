package com.sladamos.launcher;

import com.sladamos.HomeApp;
import java.net.InetAddress;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

public class SpringApplicationStarter implements ApplicationStarter {

    private static final List<Integer> PREFERRED_PORTS = List.of(80, 41810);
    private static final int DESKTOP_CONNECTIONS = 3;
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
        SpringApplication application = new SpringApplication(HomeApp.class);
        application.setHeadless(false);
        RunMarker runMarker = new RunMarker(homeAppFolder.runMarkerFile());
        CrashReports crashReports = new CrashReports(crashReportFolders(), homeAppFolder.crashFolder());
        application.addListeners(
                new HomeAppBooksFolderMove(homeAppFolder),
                new PersistentDatabaseCheck(),
                new PreviousRunCheck(runMarker, crashReports),
                new CleanExitMark(runMarker));
        application.setDefaultProperties(desktopProperties(port));
        ConfigurableApplicationContext context = application.run(arguments);
        return new SpringRunningApplication(context);
    }

    private List<Path> crashReportFolders() {
        Path temporaryFolder = Path.of(System.getProperty("java.io.tmpdir"));
        Path workingFolder = Path.of(System.getProperty("user.dir"));
        return List.of(temporaryFolder, workingFolder);
    }

    private Map<String, Object> desktopProperties(int port) {
        String loopbackAddress = InetAddress.getLoopbackAddress().getHostAddress();
        return Map.of(
                "server.port", port,
                "server.address", loopbackAddress,
                "spring.profiles.default", "local",
                "spring.datasource.hikari.maximum-pool-size", DESKTOP_CONNECTIONS,
                "spring.datasource.hikari.minimum-idle", 1);
    }
}
