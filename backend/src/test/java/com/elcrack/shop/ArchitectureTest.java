package com.elcrack.shop;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.elcrack.shop", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainIsPureJava = classes().that().resideInAPackage("..domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "com.elcrack.shop..domain..");

    @ArchTest
    static final ArchRule applicationOnlyKnowsDomainAndTransactions = classes()
            .that().resideInAPackage("..application..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "com.elcrack.shop..domain..",
                    "com.elcrack.shop..application..", "org.springframework.stereotype..",
                    "org.springframework.transaction.annotation..");

    @ArchTest
    static final ArchRule portsAreInterfaces = classes()
            .that().resideInAPackage("..port..").and().areTopLevelClasses().should().beInterfaces();

    @ArchTest
    static final ArchRule webNeverTouchesPersistence = noClasses().that().resideInAPackage("..adapter.in..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.out.persistence..");

    @ArchTest
    static final ArchRule orderingCoreIgnoresOtherModules = noClasses()
            .that(resideInAPackage("..ordering..")
                    .and(resideInAnyPackage("..domain..", "..application..", "..in.web..")))
            .should().dependOnClassesThat().resideInAnyPackage("..catalog..", "..identity..");

    @ArchTest
    static final ArchRule catalogAndIdentityAreIndependent = noClasses()
            .that().resideInAnyPackage("..shop.catalog..", "..shop.identity..")
            .should().dependOnClassesThat().resideInAPackage("..shop.ordering..");
}
