package br.com.all.zip.infrastructure;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Regras da arquitetura hexagonal. Fica em infrastructure, o único módulo que enxerga as três camadas.
 */
@AnalyzeClasses(packages = "br.com.all.zip", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainUsesOnlyTheJdk = noClasses()
            .that().resideInAPackage("br.com.all.zip.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta..", "org.hibernate..",
                    "com.fasterxml.jackson..", "tools.jackson..")
            .because("o domínio não depende de framework");

    @ArchTest
    static final ArchRule domainDoesNotSeeOuterLayers = noClasses()
            .that().resideInAPackage("br.com.all.zip.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "br.com.all.zip.application..", "br.com.all.zip.infrastructure..");

    @ArchTest
    static final ArchRule applicationDoesNotSeeInfrastructure = noClasses()
            .that().resideInAPackage("br.com.all.zip.application..")
            .should().dependOnClassesThat().resideInAPackage("br.com.all.zip.infrastructure..");

    @ArchTest
    static final ArchRule controllersDependOnUseCasesNotServices = noClasses()
            .that().resideInAPackage("br.com.all.zip.infrastructure.adpter.inbound..")
            .should().dependOnClassesThat().resideInAPackage("br.com.all.zip.application..service..")
            .because("controllers falam com os casos de uso (port de entrada)");

    @ArchTest
    static final ArchRule jpaEntitiesStayInPersistence = noClasses()
            .that().resideOutsideOfPackage("br.com.all.zip.infrastructure.adpter.outbound.persistence..")
            .should().dependOnClassesThat().resideInAPackage(
                    "br.com.all.zip.infrastructure.adpter.outbound.persistence.entity..");
}
