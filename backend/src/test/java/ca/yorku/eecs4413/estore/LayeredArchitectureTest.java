package ca.yorku.eecs4413.estore;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Enforces the MVC + DAO layering at build time. If a controller calls a DAO directly,
 * a DAO calls a service, or a model depends on anything, {@code ./mvnw test} fails and
 * names the offending class.
 */
@AnalyzeClasses(packages = "ca.yorku.eecs4413.estore", importOptions = ImportOption.DoNotIncludeTests.class)
class LayeredArchitectureTest {

    @ArchTest
    static final ArchRule layers_only_call_the_layer_below = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Controller").definedBy("..controller..")
            .layer("Service").definedBy("..service..")
            .layer("DAO").definedBy("..dao..")
            .layer("Model").definedBy("..model..")
            .layer("Config").definedBy("..config..")

            .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
            .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller")
            .whereLayer("DAO").mayOnlyBeAccessedByLayers("Service")
            .whereLayer("Model").mayOnlyBeAccessedByLayers("Controller", "Service", "DAO")
            .whereLayer("Config").mayNotBeAccessedByAnyLayer();
}
