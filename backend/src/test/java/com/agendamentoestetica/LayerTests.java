package com.agendamentoestetica;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

/** Mantém cada classe no pacote da sua camada. Veja docs/adr/0018-pacotes-por-camada.md. */
class LayerTests {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackagesOf(AgendamentoEsteticaApplication.class);

    @Test
    void classesStayInThePackageOfTheirLayer() {
        classes().that().areAnnotatedWith(RestController.class).should().resideInAPackage("..controller").check(CLASSES);
        classes().that().areAnnotatedWith(Service.class).should().resideInAPackage("..service").check(CLASSES);
        classes().that().areAssignableTo(Repository.class).should().resideInAPackage("..repository").check(CLASSES);
        classes().that().areAnnotatedWith(Entity.class).should().resideInAPackage("..entity").check(CLASSES);
        classes().that().areEnums().and().areTopLevelClasses().should().resideInAPackage("..enums").check(CLASSES);
    }

    @Test
    void controllersReachDataOnlyThroughServices() {
        noClasses().that().resideInAPackage("..controller")
                .should().dependOnClassesThat().resideInAnyPackage("..repository", "..entity")
                .check(CLASSES);
    }

    @Test
    void innerLayersDoNotKnowTheControllers() {
        noClasses().that().resideInAnyPackage("..service", "..repository", "..entity", "..enums", "..dto", "..mapper")
                .should().dependOnClassesThat().resideInAPackage("..controller")
                .check(CLASSES);
    }
}
