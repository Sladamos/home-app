package com.sladamos.trips;

import com.sladamos.core.HomeAppModule;
import com.sladamos.core.ModuleDescription;
import com.sladamos.core.ModuleLook;
import com.sladamos.core.ModuleNames;
import com.sladamos.core.ShareableModule;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

@Configuration
@PropertySource("classpath:trips-module.properties")
public class TripsModule implements HomeAppModule, ShareableModule {

    public static final String ID = "trips";

    public static final String SHARED_ROLE = "trips_shared";

    private static final ModuleDescription DESCRIPTION =
            new ModuleDescription(ID, new ModuleLook("map", "coral"), new ModuleNames("Wycieczki", "Trips"));

    @Override
    public ModuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public String moduleId() {
        return ID;
    }

    @Override
    public String sharedRole() {
        return SHARED_ROLE;
    }

    @Bean
    public GroupedOpenApi tripsApi() {
        Info info = new Info().title("Home App Trips API").version("1");
        Server server = new Server().url("/");
        return GroupedOpenApi.builder()
                .group("trips")
                .pathsToMatch("/api/trips/**")
                .addOpenApiCustomizer(openApi -> openApi.info(info).servers(List.of(server)))
                .build();
    }
}
