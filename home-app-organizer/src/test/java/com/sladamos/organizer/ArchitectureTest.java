package com.sladamos.organizer;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.codeUnits;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Set;
import org.springframework.web.bind.annotation.RequestMapping;

@AnalyzeClasses(packages = "com.sladamos.organizer", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final int MOST_ARGUMENTS = 2;

    private static final Set<String> LANGUAGE_BASE_CLASSES =
            Set.of("java.lang.Object", "java.lang.Enum", "java.lang.Record");

    @ArchTest
    private static final ArchRule independentOfTheLibrary =
            noClasses().should().dependOnClassesThat().resideInAPackage("com.sladamos.book..");

    @ArchTest
    private static final ArchRule noAbstractClasses =
            classes().that().areNotInterfaces().should().notHaveModifier(JavaModifier.ABSTRACT);

    @ArchTest
    private static final ArchRule compositionOverInheritance = classes()
            .that()
            .areNotInterfaces()
            .and()
            .areNotAssignableTo(Throwable.class)
            .should(new ArchCondition<JavaClass>("extend nothing but Object, Enum or Record") {
                @Override
                public void check(JavaClass javaClass, ConditionEvents events) {
                    javaClass
                            .getRawSuperclass()
                            .map(JavaClass::getName)
                            .filter(superclass -> !LANGUAGE_BASE_CLASSES.contains(superclass))
                            .ifPresent(superclass -> events.add(SimpleConditionEvent.violated(
                                    javaClass, javaClass.getName() + " extends " + superclass)));
                }
            });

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
                    "lombok..")
            .allowEmptyShould(true);

    @ArchTest
    private static final ArchRule domainShouldNotDependOnOuterLayers = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..application..", "..infrastructure..", "..api..")
            .allowEmptyShould(true);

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
    private static final ArchRule noDefaultMethods = methods()
            .that()
            .areDeclaredInClassesThat()
            .areInterfaces()
            .and()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .should()
            .haveModifier(JavaModifier.ABSTRACT)
            .allowEmptyShould(true);

    @ArchTest
    private static final ArchRule staticFieldsAreConstants = fields().that()
            .areStatic()
            .and()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .and()
            .areDeclaredInClassesThat()
            .areNotEnums()
            .should()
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

    @ArchTest
    private static final ArchRule methodsTakeFewArguments = methods()
            .that()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .and()
            .areNotMetaAnnotatedWith(RequestMapping.class)
            .should(new ArchCondition<JavaMethod>("take at most " + MOST_ARGUMENTS + " arguments") {
                @Override
                public void check(JavaMethod method, ConditionEvents events) {
                    int arguments = method.getRawParameterTypes().size();
                    if (arguments > MOST_ARGUMENTS) {
                        String message = method.getFullName() + " takes " + arguments;
                        events.add(SimpleConditionEvent.violated(method, message));
                    }
                }
            });

    @ArchTest
    private static final ArchRule noPackagePrivateClasses = noClasses()
            .that()
            .areNotAnonymousClasses()
            .and()
            .doNotHaveSimpleName("package-info")
            .should()
            .bePackagePrivate();

    @ArchTest
    private static final ArchRule noPackagePrivateMethods = noMethods()
            .that()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .should()
            .bePackagePrivate();

    @ArchTest
    private static final ArchRule noPackagePrivateConstructors = constructors()
            .that()
            .areDeclaredInClassesThat()
            .areNotAnonymousClasses()
            .and()
            .areDeclaredInClassesThat()
            .areNotEnums()
            .should()
            .notBePackagePrivate();

    @ArchTest
    private static final ArchRule noPackagePrivateFields =
            noFields().that().doNotHaveModifier(JavaModifier.SYNTHETIC).should().bePackagePrivate();
}
