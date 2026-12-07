package com.sladamos.core;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration
public class TestModules {

    @Bean
    public HomeAppModule library() {
        return () -> new ModuleDescription("books", "book", new ModuleNames("Biblioteka", "Library"));
    }

    @Bean
    public HomeAppModule finance() {
        return () -> new ModuleDescription("finance", "money", new ModuleNames("Finanse", "Finance"));
    }
}
