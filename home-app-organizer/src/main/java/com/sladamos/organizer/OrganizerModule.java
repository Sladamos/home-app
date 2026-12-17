package com.sladamos.organizer;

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
@PropertySource("classpath:organizer-module.properties")
public class OrganizerModule implements HomeAppModule {

    private static final ModuleDescription DESCRIPTION = new ModuleDescription(
            "organizer", new ModuleLook("calendar", "amber"), new ModuleNames("Organizer", "Organizer"));

    @Override
    public ModuleDescription description() {
        return DESCRIPTION;
    }

    @Bean
    public GroupedOpenApi organizerApi() {
        Info info = new Info().title("Home App Organizer API").version("1");
        Server server = new Server().url("/");
        return GroupedOpenApi.builder()
                .group("organizer")
                .pathsToMatch("/api/organizer/**")
                .addOpenApiCustomizer(openApi -> openApi.info(info).servers(List.of(server)))
                .build();
    }
}
