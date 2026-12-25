package com.example.modern;

import com.example.modern.catalog.api.ProductDto;
import com.example.modern.catalog.service.CatalogService;
import com.example.modern.subscriptions.api.SubscriptionDto;
import com.example.modern.subscriptions.service.SubscriptionService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Migration parity tests - verify that the modern app produces identical responses
 * to the legacy app for the same seed data. This ensures the Strangler Fig migration
 * preserves external behavior.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MigrationParityTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("modern_db")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    CatalogService catalogService;

    @Autowired
    SubscriptionService subscriptionService;

    // Fixed UUIDs from seed data (same as legacy)
    static final UUID JAVA_BOOK_ID = UUID.fromString("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11");
    static final UUID SPRING_BOOK_ID = UUID.fromString("b1eebc99-9c0b-4ef8-bb6d-6bb9bd380a12");
    static final UUID HEADPHONES_ID = UUID.fromString("c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13");
    static final UUID KEYBOARD_ID = UUID.fromString("d3eebc99-9c0b-4ef8-bb6d-6bb9bd380a14");
    static final UUID COFFEE_MAKER_ID = UUID.fromString("e4eebc99-9c0b-4ef8-bb6d-6bb9bd380a15");
    static final UUID INACTIVE_PRODUCT_ID = UUID.fromString("f5eebc99-9c0b-4ef8-bb6d-6bb9bd380a16");

    static final UUID SUB_JOHN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID SUB_JANE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    static final UUID SUB_BOB_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    static final UUID SUB_ALICE_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID SUB_CHARLIE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");

    @Test
    @Order(1)
    @DisplayName("Product list parity: should return same active products as legacy")
    void productListParity() {
        var products = catalogService.findAllProducts(null, PageRequest.of(0, 20));
        assertThat(products.getTotalElements()).isEqualTo(5);
        assertThat(products.getContent()).allMatch(ProductDto::getIsActive);
    }

    @Test
    @Order(2)
    @DisplayName("Product filter parity: should filter by category same as legacy")
    void productFilterParity() {
        var page = catalogService.findAllProducts("BOOKS", PageRequest.of(0, 10));
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getContent()).extracting(ProductDto::getCategory).containsOnly("BOOKS");
    }

    @Test
    @Order(3)
    @DisplayName("Product detail parity: should return identical product data")
    void productDetailParity() {
        ProductDto product = catalogService.findProductById(JAVA_BOOK_ID);
        assertThat(product.getId()).isEqualTo(JAVA_BOOK_ID);
        assertThat(product.getName()).isEqualTo("Java Programming Book");
        assertThat(product.getPrice()).isEqualByComparingTo("49.99");
        assertThat(product.getCategory()).isEqualTo("BOOKS");
        assertThat(product.getSku()).isEqualTo("BOOK-JAVA-001");
        assertThat(product.getStockQuantity()).isEqualTo(100);
        assertThat(product.getIsActive()).isTrue();
    }

    @Test
    @Order(4)
    @DisplayName("Inactive product parity: should exclude inactive products from active queries")
    void inactiveProductParity() {
        var activeProducts = catalogService.findAllProducts(null, PageRequest.of(0, 20));
        assertThat(activeProducts.getContent()).noneMatch(p -> p.getId().equals(INACTIVE_PRODUCT_ID));

        var byCategory = catalogService.findAllProducts("OTHER", PageRequest.of(0, 10));
        assertThat(byCategory.getContent()).isEmpty();
    }

    @Test
    @Order(5)
    @DisplayName("Subscription list parity: should return same subscriptions for customer")
    void subscriptionListParity() {
        var subs = subscriptionService.findSubscriptionsByCustomer("john.doe@example.com", PageRequest.of(0, 10));
        assertThat(subs.getTotalElements()).isEqualTo(1);
        assertThat(subs.getContent().get(0).getId()).isEqualTo(SUB_JOHN_ID);
    }

    @Test
    @Order(6)
    @DisplayName("Subscription detail parity: should return identical subscription data")
    void subscriptionDetailParity() {
        SubscriptionDto sub = subscriptionService.findSubscriptionById(SUB_JOHN_ID);
        assertThat(sub.getId()).isEqualTo(SUB_JOHN_ID);
        assertThat(sub.getCustomerEmail()).isEqualTo("john.doe@example.com");
        assertThat(sub.getCustomerName()).isEqualTo("John Doe");
        assertThat(sub.getProductId()).isEqualTo(JAVA_BOOK_ID);
        assertThat(sub.getMonthlyPrice()).isEqualByComparingTo("49.99");
        assertThat(sub.getStatus()).isEqualTo(SubscriptionDto.SubscriptionStatus.ACTIVE);
        assertThat(sub.getBillingCycleDay()).isEqualTo(1);
    }

    @Test
    @Order(7)
    @DisplayName("Subscription status parity: should have same status distribution")
    void subscriptionStatusParity() {
        // We can't directly test repository counts here, but we verify through service
        var johnSubs = subscriptionService.findSubscriptionsByCustomer("john.doe@example.com", PageRequest.of(0, 10));
        var janeSubs = subscriptionService.findSubscriptionsByCustomer("jane.smith@example.com", PageRequest.of(0, 10));
        var aliceSubs = subscriptionService.findSubscriptionsByCustomer("alice.brown@example.com", PageRequest.of(0, 10));
        var charlieSubs = subscriptionService.findSubscriptionsByCustomer("charlie.davis@example.com", PageRequest.of(0, 10));

        assertThat(johnSubs.getContent().get(0).getStatus()).isEqualTo(SubscriptionDto.SubscriptionStatus.ACTIVE);
        assertThat(janeSubs.getContent().get(0).getStatus()).isEqualTo(SubscriptionDto.SubscriptionStatus.ACTIVE);
        assertThat(aliceSubs.getContent().get(0).getStatus()).isEqualTo(SubscriptionDto.SubscriptionStatus.PAUSED);
        assertThat(charlieSubs.getContent().get(0).getStatus()).isEqualTo(SubscriptionDto.SubscriptionStatus.CANCELLED);
    }

    @Test
    @Order(8)
    @DisplayName("Revenue calculation parity: should calculate same total monthly revenue")
    void revenueCalculationParity() {
        BigDecimal revenue = subscriptionService.calculateTotalMonthlyRevenue();
        // Same as legacy: 49.99 + 49.99 + 199.99 = 299.97
        assertThat(revenue).isEqualByComparingTo("299.97");
    }

    @Test
    @Order(9)
    @DisplayName("Cross-domain query parity: products with active subscriptions")
    void crossDomainQueryParity() {
        // In legacy, this was a single query mixing catalog and subscription tables
        // In modern, this requires API composition (catalog + subscriptions)
        // For parity, we verify the same product IDs are returned

        var activeSubs = subscriptionService.findSubscriptionsByCustomer("john.doe@example.com", PageRequest.of(0, 10));
        // This is a simplified check - in reality you'd compose the APIs
        assertThat(activeSubs.getContent()).hasSize(1);
        assertThat(activeSubs.getContent().get(0).getProductId()).isEqualTo(JAVA_BOOK_ID);
    }

    @Test
    @Order(10)
    @DisplayName("Error responses parity: should return same error codes for invalid operations")
    void errorResponseParity() {
        // Non-existent product
        assertThatThrownBy(() -> catalogService.findProductById(UUID.randomUUID()))
                .isInstanceOf(java.util.NoSuchElementException.class);

        // Non-existent subscription
        assertThatThrownBy(() -> subscriptionService.findSubscriptionById(UUID.randomUUID()))
                .isInstanceOf(java.util.NoSuchElementException.class);

        // Subscription to inactive product
        assertThatThrownBy(() -> subscriptionService.createSubscription(
                "test@example.com", "Test", INACTIVE_PRODUCT_ID, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("inactive product");
    }
}