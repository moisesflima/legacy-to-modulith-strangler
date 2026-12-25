package com.example.modern.arch;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ModuleStructureTest {

    @Autowired
    ApplicationModules modules;

    @Test
    @DisplayName("Should verify module structure and dependencies")
    void shouldVerifyModuleStructure() {
        // This is the key Spring Modulith verification
        // It ensures no illegal dependencies between modules
        modules.verify();
    }

    @Test
    @DisplayName("Should have expected modules")
    void shouldHaveExpectedModules() {
        var moduleNames = modules.stream()
                .map(m -> m.getName())
                .toList();

        assertThat(moduleNames)
                .containsExactlyInAnyOrder("catalog", "subscriptions", "billing");
    }

    @Test
    @DisplayName("Should verify catalog module has no incoming dependencies from subscriptions or billing")
    void shouldVerifyCatalogModuleIndependence() {
        var catalogModule = modules.getByName("catalog").orElseThrow();
        var subscriptionsModule = modules.getByName("subscriptions").orElseThrow();
        var billingModule = modules.getByName("billing").orElseThrow();

        // Catalog should not depend on subscriptions or billing
        assertThat(catalogModule.getDependencies())
                .doesNotContain(subscriptionsModule)
                .doesNotContain(billingModule);
    }

    @Test
    @DisplayName("Should verify subscriptions module depends on catalog but not billing")
    void shouldVerifySubscriptionsModuleDependencies() {
        var catalogModule = modules.getByName("catalog").orElseThrow();
        var subscriptionsModule = modules.getByName("subscriptions").orElseThrow();
        var billingModule = modules.getByName("billing").orElseThrow();

        // Subscriptions should depend on catalog (for product validation)
        assertThat(subscriptionsModule.getDependencies()).contains(catalogModule);
        // Subscriptions should not depend on billing
        assertThat(subscriptionsModule.getDependencies()).doesNotContain(billingModule);
    }

    @Test
    @DisplayName("Should verify billing module depends on subscriptions")
    void shouldVerifyBillingModuleDependencies() {
        var subscriptionsModule = modules.getByName("subscriptions").orElseThrow();
        var billingModule = modules.getByName("billing").orElseThrow();

        // Billing should depend on subscriptions (for event handling)
        assertThat(billingModule.getDependencies()).contains(subscriptionsModule);
    }

    @Test
    @DisplayName("Should generate module documentation")
    void shouldGenerateDocumentation() throws IOException {
        Documenter documenter = new Documenter(modules);
        documenter.writeModulesAsPlantUml();
        documenter.writeIndividualModulesAsPlantUml();

        // Verify files were created
        var baseDir = new java.io.File("target/modulith-docs");
        assertThat(baseDir).exists();
        assertThat(baseDir.listFiles()).isNotEmpty();
    }
}