package com.sladamos.finance;

import com.sladamos.core.HomeAppModule;
import com.sladamos.core.ModuleDescription;
import com.sladamos.core.ModuleLook;
import com.sladamos.core.ModuleNames;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FinanceModule implements HomeAppModule {

    private static final ModuleDescription DESCRIPTION =
            new ModuleDescription("finance", new ModuleLook("dollar", "teal"), new ModuleNames("Finanse", "Finance"));

    @Override
    public ModuleDescription description() {
        return DESCRIPTION;
    }

    @Bean
    public FinanceMigrations financeMigrations(DataSource dataSource) {
        return new FinanceMigrations(dataSource);
    }
}
