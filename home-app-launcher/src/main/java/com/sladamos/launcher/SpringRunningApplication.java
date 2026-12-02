package com.sladamos.launcher;

import java.net.URI;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

public class SpringRunningApplication implements RunningApplication {

    private final ConfigurableApplicationContext context;

    public SpringRunningApplication(ConfigurableApplicationContext context) {
        this.context = context;
    }

    @Override
    public URI address() {
        String port = context.getEnvironment().getRequiredProperty("local.server.port");
        return URI.create("http://localhost:" + port + "/");
    }

    @Override
    public void close() {
        int exitCode = SpringApplication.exit(context);
        System.exit(exitCode);
    }
}
