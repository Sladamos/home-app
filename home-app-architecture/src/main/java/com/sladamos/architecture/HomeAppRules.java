package com.sladamos.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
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
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Set;

/** The rules every part of HomeApp keeps; a part runs them with {@code ArchTests.in(HomeAppRules.class)}. */
public final class HomeAppRules {

    private static final int MOST_ARGUMENTS = 2;
    private static final String SERVICE = "org.springframework.stereotype.Service";
    private static final String REST_CONTROLLER = "org.springframework.web.bind.annotation.RestController";
    private static final String REQUEST_MAPPING = "org.springframework.web.bind.annotation.RequestMapping";
    private static final String SPRING_DATA_REPOSITORY = "org.springframework.data.repository.Repository";

    private static final LibraryOverride LIBRARY_OVERRIDE = new LibraryOverride();

    private static final Set<String> LANGUAGE_BASE_CLASSES =
            Set.of("java.lang.Object", "java.lang.Enum", "java.lang.Record");

    @ArchTest
    public static final ArchRule noAbstractClasses =
            classes().that().areNotInterfaces().should().notHaveModifier(JavaModifier.ABSTRACT);

    @ArchTest
    public static final ArchRule compositionOverInheritance = classes()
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
    public static final ArchRule domainShouldNotDependOnFrameworks = noClasses()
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
    public static final ArchRule domainShouldNotDependOnOuterLayers = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..application..", "..infrastructure..", "..api..")
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule applicationShouldNotDependOnAdapters = noClasses()
            .that()
            .resideInAPackage("..application..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..infrastructure..", "..api..")
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule noStaticMethods = noMethods()
            .that()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .and()
            .doNotHaveName("main")
            .and()
            .areDeclaredInClassesThat()
            .areNotEnums()
            .should()
            .beStatic()
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule noDefaultMethods = methods()
            .that()
            .areDeclaredInClassesThat()
            .areInterfaces()
            .and()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .should()
            .haveModifier(JavaModifier.ABSTRACT)
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule staticFieldsAreConstants = fields().that()
            .areStatic()
            .and()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .and()
            .areDeclaredInClassesThat()
            .areNotEnums()
            .should()
            .beFinal()
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule instanceofOnlyInEquals = codeUnits()
            .that()
            .doNotHaveName("equals")
            .should(new ArchCondition<JavaCodeUnit>("not use instanceof") {
                @Override
                public void check(JavaCodeUnit codeUnit, ConditionEvents events) {
                    codeUnit.getInstanceofChecks()
                            .forEach(check -> events.add(SimpleConditionEvent.violated(
                                    check, codeUnit.getDescription() + " uses instanceof")));
                }
            })
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule methodsTakeFewArguments = methods()
            .that()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .and()
            .areNotMetaAnnotatedWith(REQUEST_MAPPING)
            .should(new ArchCondition<JavaMethod>("take at most " + MOST_ARGUMENTS + " arguments") {
                @Override
                public void check(JavaMethod method, ConditionEvents events) {
                    int arguments = method.getRawParameterTypes().size();
                    if (arguments > MOST_ARGUMENTS && !LIBRARY_OVERRIDE.isTrueFor(method)) {
                        String message = method.getFullName() + " takes " + arguments;
                        events.add(SimpleConditionEvent.violated(method, message));
                    }
                }
            })
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule servicesEndWithService = classes()
            .that()
            .areAnnotatedWith(SERVICE)
            .should()
            .haveSimpleNameEndingWith("Service")
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule controllersEndWithControllerInApi = classes()
            .that()
            .areAnnotatedWith(REST_CONTROLLER)
            .should()
            .haveSimpleNameEndingWith("Controller")
            .andShould()
            .resideInAPackage("..api..")
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule repositoriesEndWithRepositoryInInfrastructure = classes()
            .that()
            .areAssignableTo(SPRING_DATA_REPOSITORY)
            .should()
            .haveSimpleNameEndingWith("Repository")
            .andShould()
            .resideInAPackage("..infrastructure..")
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule controllersReachOnlyMappersAndServices = noClasses()
            .that()
            .areAnnotatedWith(REST_CONTROLLER)
            .should()
            .dependOnClassesThat(resideInAnyPackage("..domain..", "..infrastructure..")
                    .or(assignableTo(SPRING_DATA_REPOSITORY))
                    .and(not(resideInAnyPackage("java..", "org.springframework.."))))
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule noPackagePrivateClasses = noClasses()
            .that()
            .areNotAnonymousClasses()
            .and()
            .doNotHaveSimpleName("package-info")
            .should()
            .bePackagePrivate()
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule noPackagePrivateMethods = noMethods()
            .that()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .should()
            .bePackagePrivate()
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule noPackagePrivateConstructors = constructors()
            .that()
            .areDeclaredInClassesThat()
            .areNotAnonymousClasses()
            .and()
            .areDeclaredInClassesThat()
            .areNotEnums()
            .should()
            .notBePackagePrivate()
            .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule noPackagePrivateFields = noFields()
            .that()
            .doNotHaveModifier(JavaModifier.SYNTHETIC)
            .should()
            .bePackagePrivate()
            .allowEmptyShould(true);

    private HomeAppRules() {}
}
