package com.sladamos.flat;

import com.sladamos.core.HomeAppModule;
import com.sladamos.core.ModuleDescription;
import com.sladamos.core.ModuleLook;
import com.sladamos.core.ModuleNames;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

@Configuration
@PropertySource("classpath:flat-module.properties")
public class FlatModule implements HomeAppModule {

    private static final ModuleDescription DESCRIPTION =
            new ModuleDescription("flat", new ModuleLook("home", "blue"), new ModuleNames("Mieszkanie", "Flat"));

    @Override
    public ModuleDescription description() {
        return DESCRIPTION;
    }

    @Bean
    public GroupedOpenApi flatApi() {
        Info info = new Info().title("Home App Flat API").version("1");
        Server server = new Server().url("/");
        return GroupedOpenApi.builder()
                .group("flat")
                .pathsToMatch("/api/flat/**")
                .addOpenApiCustomizer(openApi -> openApi.info(info).servers(List.of(server)))
                .build();
    }
}
