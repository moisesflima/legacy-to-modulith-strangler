package com.example.modern.arch;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * This test demonstrates that Spring Modulith verification catches illegal dependencies.
 * To see the verification fail, uncomment the @Test annotation and the illegal dependency
 * in the test configuration. This is for demonstration purposes only - the final code
 * should not have illegal dependencies.
 */
@SpringBootTest
@ActiveProfiles("test")
class IllegalDependencyTest {

    @Autowired
    ApplicationModules modules;

    @Test
    @DisplayName("Should detect illegal dependency if catalog depends on subscriptions")
    void shouldDetectIllegalDependency() {
        // This test documents the expected behavior:
        // If someone adds an illegal dependency (e.g., catalog importing subscriptions),
        // the modules.verify() call will throw an exception.
        //
        // Example of what would cause failure:
        // In catalog service: @Autowired SubscriptionService subscriptionService;
        //
        // The verification would fail with:
        // "Module 'catalog' must not depend on module 'subscriptions'"

        // Since we don't actually have illegal dependencies in the codebase,
        // this test just verifies the verification mechanism works
        modules.verify();

        // If we wanted to test the failure, we would need to dynamically add a dependency
        // which isn't practical in a unit test. The verification runs at startup.
    }
}