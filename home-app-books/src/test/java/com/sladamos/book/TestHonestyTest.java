package com.sladamos.book;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Disabled;

@AnalyzeClasses(packages = "com.sladamos", importOptions = ImportOption.OnlyIncludeTests.class)
class TestHonestyTest {

    @ArchTest
    private static final ArchRule noDisabledTestClasses = noClasses().should().beAnnotatedWith(Disabled.class);

    @ArchTest
    private static final ArchRule noDisabledTestMethods = noMethods().should().beAnnotatedWith(Disabled.class);
}
