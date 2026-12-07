package com.sladamos;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class AssembledModulesTest {

    @Test
    void keepsTheBoundariesBetweenAllAssembledModules() {
        ApplicationModules.of(HomeApp.class).verify();
    }
}
