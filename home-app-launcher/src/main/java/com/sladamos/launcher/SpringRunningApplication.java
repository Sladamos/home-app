package com.sladamos.launcher;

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
    public void close() {
        int exitCode = SpringApplication.exit(context);
        System.exit(exitCode);
    }
}
