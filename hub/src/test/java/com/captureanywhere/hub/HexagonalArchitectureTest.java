package com.captureanywhere.hub;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** TC-14-08: the dependency rules of ADR-002 and ADR-014. */
@AnalyzeClasses(packages = "com.captureanywhere.hub", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

    private static final String DOMAIN = "com.captureanywhere.hub.domain..";
    private static final String APPLICATION = "com.captureanywhere.hub.application..";

    @ArchTest
    static final ArchRule domainIsPlainJava = classes()
            .that().resideInAPackage(DOMAIN)
            .should().onlyDependOnClassesThat().resideInAnyPackage(DOMAIN, "java..")
            .because("the business rules are tested without a network or a database (ADR-002)");

    @ArchTest
    static final ArchRule applicationKnowsNoAdapter = classes()
            .that().resideInAPackage(APPLICATION)
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                    APPLICATION, DOMAIN, "java..", "org.slf4j..",
                    "org.springframework.transaction.annotation..")
            .because("a use case never names a CRM (ADR-014)");

    @ArchTest
    static final ArchRule crmAdaptersAreIndependent = slices()
            .matching("com.captureanywhere.hub.adapters.out.crm.(*)..")
            .should().notDependOnEachOther()
            .because("changing a CRM does not touch the others (ADR-014)");
}