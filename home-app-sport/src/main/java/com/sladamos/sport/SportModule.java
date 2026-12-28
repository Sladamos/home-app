package com.sladamos.sport;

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
@PropertySource("classpath:sport-module.properties")
public class SportModule implements HomeAppModule {

    private static final ModuleDescription DESCRIPTION =
            new ModuleDescription("sport", new ModuleLook("pulse", "green"), new ModuleNames("Sport", "Sport"));

    @Override
    public ModuleDescription description() {
        return DESCRIPTION;
    }

    @Bean
    public GroupedOpenApi sportApi() {
        Info info = new Info().title("Home App Sport API").version("1");
        Server server = new Server().url("/");
        return GroupedOpenApi.builder()
                .group("sport")
                .pathsToMatch("/api/sport/**")
                .addOpenApiCustomizer(openApi -> openApi.info(info).servers(List.of(server)))
                .build();
    }
}
