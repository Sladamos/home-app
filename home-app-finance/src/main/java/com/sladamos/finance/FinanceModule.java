package com.sladamos.finance;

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
@PropertySource("classpath:finance-module.properties")
public class FinanceModule implements HomeAppModule {

    private static final ModuleDescription DESCRIPTION =
            new ModuleDescription("finance", new ModuleLook("dollar", "teal"), new ModuleNames("Finanse", "Finance"));

    @Override
    public ModuleDescription description() {
        return DESCRIPTION;
    }

    @Bean
    public GroupedOpenApi financeApi() {
        Info info = new Info().title("Home App Finance API").version("1");
        Server server = new Server().url("/");
        return GroupedOpenApi.builder()
                .group("finance")
                .pathsToMatch("/api/finance/**")
                .addOpenApiCustomizer(openApi -> openApi.info(info).servers(List.of(server)))
                .build();
    }
}
