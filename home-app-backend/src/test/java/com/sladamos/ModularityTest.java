package com.sladamos;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTest {

    @Test
    void shouldRespectModuleBoundaries() {
        ApplicationModules.of(HomeApp.class).verify();
    }
}
