package com.sladamos.book;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.codeUnits;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

@AnalyzeClasses(packages = "com.sladamos", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    private static final ArchRule domainShouldNotDependOnFrameworks = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "org.springframework..",
                    "jakarta.persistence..",
                    "org.hibernate..",
                    "tools.jackson..",
                    "com.fasterxml.jackson..",
                    "lombok..");

    @ArchTest
    private static final ArchRule domainShouldNotDependOnOuterLayers = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..application..", "..infrastructure..", "..api..");

    @ArchTest
    private static final ArchRule applicationShouldNotDependOnAdapters = noClasses()
            .that()
            .resideInAPackage("..application..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..infrastructure..", "..api..")
            .allowEmptyShould(true);

    @ArchTest
    private static final ArchRule noStaticMethods = noMethods()
            .that()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .and()
            .doNotHaveName("main")
            .and()
            .areDeclaredInClassesThat()
            .areNotEnums()
            .should()
            .beStatic();

    @ArchTest
    private static final ArchRule staticFieldsArePrivateConstants = fields().that()
            .areStatic()
            .and()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .and()
            .areDeclaredInClassesThat()
            .areNotEnums()
            .should()
            .bePrivate()
            .andShould()
            .beFinal();

    @ArchTest
    private static final ArchRule instanceofOnlyInEquals = codeUnits()
            .that()
            .doNotHaveName("equals")
            .should(new ArchCondition<JavaCodeUnit>("not use instanceof") {
                @Override
                public void check(JavaCodeUnit codeUnit, ConditionEvents events) {
                    codeUnit.getInstanceofChecks()
                            .forEach(check -> events.add(SimpleConditionEvent.violated(
                                    check, codeUnit.getDescription() + " uses instanceof")));
                }
            });
}
