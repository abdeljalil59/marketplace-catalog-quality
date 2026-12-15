package io.github.abdeljalil59.catalogquality.notification;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("io.github.abdeljalil59.catalogquality.notification");

    @Test
    void leDomaineNeDependQueDuJdk() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideOutsideOfPackages("..domain..", "java..", "javax..")
                .check(CLASSES);
    }

    @Test
    void lApplicationNeDependNiDeLInfrastructureNiDeSpring() {
        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("..infrastructure..", "org.springframework..")
                .check(CLASSES);
    }
}