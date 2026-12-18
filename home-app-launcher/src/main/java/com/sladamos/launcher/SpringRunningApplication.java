package com.sladamos.launcher;

import com.sladamos.core.DesktopNoticeBoard;
import com.sladamos.core.DesktopNoticeSink;
import com.sladamos.core.module.choice.application.ModuleChoiceService;
import com.sladamos.core.module.choice.application.ModuleManager;
import java.net.URI;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

public class SpringRunningApplication implements RunningApplication {

    private final ConfigurableApplicationContext context;

    private final LocalAddress localAddress = new LocalAddress();

    public SpringRunningApplication(ConfigurableApplicationContext context) {
        this.context = context;
    }

    @Override
    public URI address() {
        int port = context.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
        return localAddress.of(port);
    }

    @Override
    public void showNotices(DesktopNoticeSink sink) {
        DesktopNoticeBoard board = context.getBean(DesktopNoticeBoard.class);
        board.attach(sink);
    }

    @Override
    public void letChooseModules(ModuleManager moduleManager) {
        ModuleChoiceService moduleChoiceService = context.getBean(ModuleChoiceService.class);
        moduleChoiceService.attach(moduleManager);
    }

    @Override
    public void close() {
        int exitCode = SpringApplication.exit(context);
        System.exit(exitCode);
    }
}
