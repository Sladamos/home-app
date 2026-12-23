package com.sladamos.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.architecture.samples.alpha.Alpha;
import com.sladamos.architecture.samples.alpha.Lonely;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModuleBoundaryTest {

    private final ClassFileImporter classFileImporter = new ClassFileImporter();
    private final ArchRule alphaAlone =
            new ModuleBoundary(List.of("com.sladamos.architecture.samples.alpha..")).rule();

    @Test
    void refusesAModuleThatReachesIntoAnotherModule() {
        JavaClasses classes = classFileImporter.importClasses(Alpha.class);

        assertThat(alphaAlone.evaluate(classes).hasViolation()).isTrue();
    }

    @Test
    void letsAModuleUseItselfCoreAndCommon() {
        JavaClasses classes = classFileImporter.importClasses(Lonely.class);

        assertThat(alphaAlone.evaluate(classes).hasViolation()).isFalse();
    }

    @Test
    void letsAModuleUseAnotherPartItIsAllowedToKnow() {
        JavaClasses classes = classFileImporter.importClasses(Alpha.class);
        ArchRule alphaWithBeta = new ModuleBoundary(List.of(
                        "com.sladamos.architecture.samples.alpha..", "com.sladamos.architecture.samples.beta.."))
                .rule();

        assertThat(alphaWithBeta.evaluate(classes).hasViolation()).isFalse();
    }
}
