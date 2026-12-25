package com.example.modern.subscriptions;

import com.example.modern.catalog.api.ProductDto;
import com.example.modern.catalog.service.CatalogService;
import com.example.modern.subscriptions.domain.Subscription;
import com.example.modern.subscriptions.repository.SubscriptionRepository;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SubscriptionServiceTest {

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
    SubscriptionRepository subscriptionRepository;

    @Autowired
    SubscriptionService subscriptionService;

    @Autowired
    CatalogService catalogService;

    static final UUID JAVA_BOOK_ID = UUID.fromString("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11");
    static final UUID HEADPHONES_ID = UUID.fromString("c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13");
    static final UUID KEYBOARD_ID = UUID.fromString("d3eebc99-9c0b-4ef8-bb6d-6bb9bd380a14");
    static final UUID COFFEE_MAKER_ID = UUID.fromString("e4eebc99-9c0b-4ef8-bb6d-6bb9bd380a15");

    static final UUID SUB_JOHN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID SUB_JANE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    static final UUID SUB_BOB_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    static final UUID SUB_ALICE_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID SUB_CHARLIE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");

    @Test
    @Order(1)
    @DisplayName("Should load seed data correctly")
    void shouldLoadSeedData() {
        assertThat(subscriptionRepository.count()).isEqualTo(5);
    }

    @Test
    @Order(2)
    @DisplayName("Should find subscriptions by customer email")
    void shouldFindSubscriptionsByCustomerEmail() {
        var subs = subscriptionService.findSubscriptionsByCustomer("john.doe@example.com", PageRequest.of(0, 10));
        assertThat(subs.getContent()).hasSize(1);
        assertThat(subs.getContent().get(0).getId()).isEqualTo(SUB_JOHN_ID);
    }

    @Test
    @Order(3)
    @DisplayName("Should find subscription by ID")
    void shouldFindSubscriptionById() {
        Subscription sub = subscriptionService.findSubscriptionById(SUB_JOHN_ID);
        assertThat(sub.getCustomerEmail()).isEqualTo("john.doe@example.com");
        assertThat(sub.getMonthlyPrice()).isEqualByComparingTo("49.99");
        assertThat(sub.getStatus()).isEqualTo(Subscription.SubscriptionStatus.ACTIVE);
    }

    @Test
    @Order(4)
    @DisplayName("Should create subscription with product validation")
    void shouldCreateSubscriptionWithProductValidation() {
        Subscription sub = subscriptionService.createSubscription(
                "new.customer@example.com",
                "New Customer",
                HEADPHONES_ID,
                1
        );

        assertThat(sub.getId()).isNotNull();
        assertThat(sub.getCustomerEmail()).isEqualTo("new.customer@example.com");
        assertThat(sub.getProductId()).isEqualTo(HEADPHONES_ID);
        assertThat(sub.getMonthlyPrice()).isEqualByComparingTo("199.99");
        assertThat(sub.getStatus()).isEqualTo(Subscription.SubscriptionStatus.ACTIVE);
    }

    @Test
    @Order(5)
    @DisplayName("Should reject subscription to inactive product")
    void shouldRejectSubscriptionToInactiveProduct() {
        UUID inactiveId = UUID.fromString("f5eebc99-9c0b-4ef8-bb6d-6bb9bd380a16");

        assertThatThrownBy(() -> subscriptionService.createSubscription(
                "test@example.com",
                "Test",
                inactiveId,
                1
        )).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("inactive product");
    }

    @Test
    @Order(6)
    @DisplayName("Should cancel subscription")
    void shouldCancelSubscription() {
        Subscription cancelled = subscriptionService.cancelSubscription(SUB_JANE_ID);
        assertThat(cancelled.getStatus()).isEqualTo(Subscription.SubscriptionStatus.CANCELLED);
        assertThat(cancelled.getCancelledAt()).isNotNull();
    }

    @Test
    @Order(7)
    @DisplayName("Should pause subscription")
    void shouldPauseSubscription() {
        Subscription paused = subscriptionService.pauseSubscription(SUB_JOHN_ID);
        assertThat(paused.getStatus()).isEqualTo(Subscription.SubscriptionStatus.PAUSED);
    }

    @Test
    @Order(8)
    @DisplayName("Should resume subscription")
    void shouldResumeSubscription() {
        subscriptionService.pauseSubscription(SUB_JOHN_ID);
        Subscription resumed = subscriptionService.resumeSubscription(SUB_JOHN_ID);
        assertThat(resumed.getStatus()).isEqualTo(Subscription.SubscriptionStatus.ACTIVE);
    }

    @Test
    @Order(9)
    @DisplayName("Should find active subscriptions by product")
    void shouldFindActiveSubscriptionsByProduct() {
        List<Subscription> activeSubs = subscriptionService.findActiveSubscriptionsByProduct(JAVA_BOOK_ID);
        assertThat(activeSubs).hasSize(2);
        assertThat(activeSubs).allMatch(s -> s.getStatus() == Subscription.SubscriptionStatus.ACTIVE);
    }

    @Test
    @Order(10)
    @DisplayName("Should count active subscriptions by product")
    void shouldCountActiveSubscriptionsByProduct() {
        long count = subscriptionService.countActiveSubscriptionsByProduct(JAVA_BOOK_ID);
        assertThat(count).isEqualTo(2);

        long zeroCount = subscriptionService.countActiveSubscriptionsByProduct(COFFEE_MAKER_ID);
        assertThat(zeroCount).isEqualTo(0);
    }

    @Test
    @Order(11)
    @DisplayName("Should calculate total monthly revenue")
    void shouldCalculateTotalMonthlyRevenue() {
        BigDecimal revenue = subscriptionService.calculateTotalMonthlyRevenue();
        // 3 active subscriptions: 49.99 + 49.99 + 199.99 = 299.97
        assertThat(revenue).isEqualByComparingTo("299.97");
    }
}