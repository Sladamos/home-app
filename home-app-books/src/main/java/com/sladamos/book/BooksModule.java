package com.sladamos.book;

import com.sladamos.core.HomeAppModule;
import com.sladamos.core.ModuleDescription;
import com.sladamos.core.ModuleLook;
import com.sladamos.core.ModuleNames;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

@Configuration
@PropertySource("classpath:books-module.properties")
public class BooksModule implements HomeAppModule {

    private static final ModuleDescription DESCRIPTION =
            new ModuleDescription("books", new ModuleLook("book", "violet"), new ModuleNames("Biblioteka", "Library"));

    @Override
    public ModuleDescription description() {
        return DESCRIPTION;
    }

    @Bean
    public GroupedOpenApi booksApi() {
        return GroupedOpenApi.builder()
                .group("books")
                .pathsToMatch("/api/books/**")
                .build();
    }
}
