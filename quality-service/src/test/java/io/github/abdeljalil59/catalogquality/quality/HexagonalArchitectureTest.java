package io.github.abdeljalil59.catalogquality.quality;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class HexagonalArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("io.github.abdeljalil59.catalogquality.quality");

    @Test
    void domaineNeDependQueDeJava() {
        classes()
                .that().resideInAPackage("..quality.domain..")
                .should().onlyDependOnClassesThat()
                .resideInAnyPackage("java..", "..quality.domain..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void applicationNeDependPasDeInfrastructure() {
        noClasses()
                .that().resideInAPackage("..quality.application..")
                .should().dependOnClassesThat().resideInAPackage("..quality.infrastructure..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void applicationNeDependPasDeSpring() {
        noClasses()
                .that().resideInAPackage("..quality.application..")
                .should().dependOnClassesThat().resideInAPackage("org.springframework..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }
}