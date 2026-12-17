package io.github.abdeljalil59.catalogquality.reporting;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {

    private static final String RACINE = "io.github.abdeljalil59.catalogquality.reporting";

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(RACINE);

    @Test
    void leDomaineNeDependQueDuJdk() {
        classes()
                .that().resideInAPackage(RACINE + ".domain..")
                .should().onlyDependOnClassesThat()
                .resideInAnyPackage("java..", RACINE + ".domain..")
                .check(CLASSES);
    }

    @Test
    void lApplicationNeDependNiDeLInfrastructureNiDeSpring() {
        noClasses()
                .that().resideInAPackage(RACINE + ".application..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(RACINE + ".infrastructure..", "org.springframework..")
                .check(CLASSES);
    }
}