package com.example.legacy;

import com.example.legacy.domain.Product;
import com.example.legacy.domain.Subscription;
import com.example.legacy.repository.ProductRepository;
import com.example.legacy.repository.SubscriptionRepository;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class LegacyCharacterizationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("legacy_db")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    ProductRepository productRepository;

    @Autowired
    SubscriptionRepository subscriptionRepository;

    // Fixed UUIDs from seed data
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
    @DisplayName("Should load seed data correctly")
    void shouldLoadSeedData() {
        assertThat(productRepository.count()).isEqualTo(6);
        assertThat(subscriptionRepository.count()).isEqualTo(5);
    }

    @Test
    @Order(2)
    @DisplayName("Should find all active products")
    void shouldFindAllActiveProducts() {
        List<Product> products = productRepository.findByIsActiveTrueOrderByNameAsc();
        assertThat(products).hasSize(5);
        assertThat(products).extracting(Product::getName)
                .containsExactly("Coffee Maker", "Java Programming Book", "Mechanical Keyboard",
                        "Spring Boot in Action", "Wireless Headphones");
    }

    @Test
    @Order(3)
    @DisplayName("Should filter products by category")
    void shouldFilterProductsByCategory() {
        var page = productRepository.findActiveByCategory("BOOKS", PageRequest.of(0, 10));
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getContent()).extracting(Product::getCategory).containsOnly("BOOKS");
    }

    @Test
    @Order(4)
    @DisplayName("Should find product by ID")
    void shouldFindProductById() {
        Product product = productRepository.findById(JAVA_BOOK_ID).orElseThrow();
        assertThat(product.getName()).isEqualTo("Java Programming Book");
        assertThat(product.getPrice()).isEqualByComparingTo("49.99");
        assertThat(product.getCategory()).isEqualTo("BOOKS");
        assertThat(product.getSku()).isEqualTo("BOOK-JAVA-001");
    }

    @Test
    @Order(5)
    @DisplayName("Should find product by SKU")
    void shouldFindProductBySku() {
        Product product = productRepository.findBySku("BOOK-JAVA-001").orElseThrow();
        assertThat(product.getId()).isEqualTo(JAVA_BOOK_ID);
    }

    @Test
    @Order(6)
    @DisplayName("Should not find inactive product in active queries")
    void shouldNotFindInactiveProductInActiveQueries() {
        var activeProducts = productRepository.findByIsActiveTrueOrderByNameAsc();
        assertThat(activeProducts).noneMatch(p -> p.getId().equals(INACTIVE_PRODUCT_ID));

        var byCategory = productRepository.findActiveByCategory("OTHER", PageRequest.of(0, 10));
        assertThat(byCategory.getContent()).isEmpty();
    }

    @Test
    @Order(7)
    @DisplayName("Should find subscriptions by customer email")
    void shouldFindSubscriptionsByCustomerEmail() {
        var subs = subscriptionRepository.findByCustomerEmail("john.doe@example.com", PageRequest.of(0, 10));
        assertThat(subs.getContent()).hasSize(1);
        assertThat(subs.getContent().get(0).getId()).isEqualTo(SUB_JOHN_ID);
    }

    @Test
    @Order(8)
    @DisplayName("Should find subscriptions by status")
    void shouldFindSubscriptionsByStatus() {
        var activeSubs = subscriptionRepository.findByStatus(Subscription.SubscriptionStatus.ACTIVE);
        assertThat(activeSubs).hasSize(3);
        assertThat(activeSubs).extracting(Subscription::getId)
                .containsExactlyInAnyOrder(SUB_JOHN_ID, SUB_JANE_ID, SUB_BOB_ID);

        var pausedSubs = subscriptionRepository.findByStatus(Subscription.SubscriptionStatus.PAUSED);
        assertThat(pausedSubs).hasSize(1);
        assertThat(pausedSubs.get(0).getId()).isEqualTo(SUB_ALICE_ID);

        var cancelledSubs = subscriptionRepository.findByStatus(Subscription.SubscriptionStatus.CANCELLED);
        assertThat(cancelledSubs).hasSize(1);
        assertThat(cancelledSubs.get(0).getId()).isEqualTo(SUB_CHARLIE_ID);
    }

    @Test
    @Order(9)
    @DisplayName("Should count active subscriptions per product")
    void shouldCountActiveSubscriptionsPerProduct() {
        long count = subscriptionRepository.countByProductIdAndStatus(JAVA_BOOK_ID, Subscription.SubscriptionStatus.ACTIVE);
        assertThat(count).isEqualTo(2);

        long zeroCount = subscriptionRepository.countByProductIdAndStatus(COFFEE_MAKER_ID, Subscription.SubscriptionStatus.ACTIVE);
        assertThat(zeroCount).isEqualTo(0);
    }

    @Test
    @Order(10)
    @DisplayName("Should create product with validation")
    void shouldCreateProductWithValidation() {
        Product newProduct = Product.builder()
                .name("New Product")
                .description("Description")
                .price(new BigDecimal("29.99"))
                .category("TEST")
                .sku("TEST-NEW-001")
                .stockQuantity(10)
                .isActive(true)
                .build();

        Product saved = productRepository.save(newProduct);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("New Product");

        // Duplicate SKU should fail
        Product duplicate = Product.builder()
                .name("Duplicate")
                .price(new BigDecimal("10.00"))
                .category("TEST")
                .sku("TEST-NEW-001")
                .stockQuantity(5)
                .isActive(true)
                .build();

        assertThatThrownBy(() -> productRepository.saveAndFlush(duplicate))
                .hasCauseInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    @Order(11)
    @DisplayName("Should create subscription linked to product")
    void shouldCreateSubscriptionLinkedToProduct() {
        Subscription sub = Subscription.builder()
                .customerEmail("new.customer@example.com")
                .customerName("New Customer")
                .productId(JAVA_BOOK_ID)
                .monthlyPrice(new BigDecimal("49.99"))
                .billingCycleDay(1)
                .status(Subscription.SubscriptionStatus.ACTIVE)
                .build();

        Subscription saved = subscriptionRepository.save(sub);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getProductId()).isEqualTo(JAVA_BOOK_ID);
    }

    @Test
    @Order(12)
    @DisplayName("Should capture baseline behavior for migration comparison")
    void shouldCaptureBaselineBehavior() {
        // This test captures the exact behavior that must be preserved during migration
        // Product listing
        var allProducts = productRepository.findByIsActiveTrue(PageRequest.of(0, 20));
        assertThat(allProducts.getTotalElements()).isEqualTo(5);

        // Product detail
        Product javaBook = productRepository.findById(JAVA_BOOK_ID).orElseThrow();
        assertThat(javaBook.getPrice()).isEqualByComparingTo("49.99");

        // Subscription listing by customer
        var johnSubs = subscriptionRepository.findByCustomerEmail("john.doe@example.com", PageRequest.of(0, 10));
        assertThat(johnSubs.getTotalElements()).isEqualTo(1);

        // Cross-domain query (legacy behavior)
        var productsWithSubs = productRepository.findAllById(
                subscriptionRepository.findByStatus(Subscription.SubscriptionStatus.ACTIVE).stream()
                        .map(Subscription::getProductId).distinct().toList()
        );
        assertThat(productsWithSubs).hasSize(3);
    }
}