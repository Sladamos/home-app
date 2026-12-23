package com.sladamos.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.lang.ArchRule;
import java.util.ArrayList;
import java.util.List;

/** A part of HomeApp uses only its own classes, core and common, so a module can be left out or stepped back alone. */
public record ModuleBoundary(List<String> ownPackages) {

    private static final List<String> SHARED_PACKAGES = List.of("com.sladamos.core..", "com.sladamos.common..");

    public ArchRule rule() {
        List<String> known = new ArrayList<>(ownPackages);
        known.addAll(SHARED_PACKAGES);
        String[] knownPackages = known.toArray(String[]::new);
        return noClasses()
                .should()
                .dependOnClassesThat(resideInAPackage("com.sladamos..").and(not(resideInAnyPackage(knownPackages))))
                .as("use only " + String.join(", ", known));
    }
}
