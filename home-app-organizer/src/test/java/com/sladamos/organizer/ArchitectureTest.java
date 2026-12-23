package com.sladamos.organizer;

import com.sladamos.architecture.ApiPrefix;
import com.sladamos.architecture.HomeAppRules;
import com.sladamos.architecture.ModuleBoundary;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.tngtech.archunit.lang.ArchRule;
import java.util.List;

@AnalyzeClasses(packages = "com.sladamos.organizer", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    private static final ArchTests homeAppRules = ArchTests.in(HomeAppRules.class);

    @ArchTest
    private static final ArchRule moduleBoundary =
            new ModuleBoundary(List.of("com.sladamos.organizer..")).rule();

    @ArchTest
    private static final ArchRule apiPrefix = new ApiPrefix("/api/organizer").rule();
}
