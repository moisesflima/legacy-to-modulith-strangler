package com.example.modern.subscriptions;

import com.example.modern.subscriptions.domain.Subscription;
import com.example.modern.subscriptions.repository.SubscriptionRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SubscriptionControllerTest {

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
    MockMvc mockMvc;

    @Autowired
    SubscriptionRepository subscriptionRepository;

    static final UUID JAVA_BOOK_ID = UUID.fromString("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11");
    static final UUID HEADPHONES_ID = UUID.fromString("c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13");

    static final UUID SUB_JOHN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID SUB_JANE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    static final UUID SUB_BOB_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Test
    @Order(1)
    @DisplayName("GET /api/subscriptions - should return subscriptions for customer")
    void shouldReturnSubscriptionsForCustomer() throws Exception {
        mockMvc.perform(get("/api/subscriptions").param("email", "john.doe@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is(SUB_JOHN_ID.toString())))
                .andExpect(jsonPath("$.content[0].customerEmail", is("john.doe@example.com")));
    }

    @Test
    @Order(2)
    @DisplayName("GET /api/subscriptions/{id} - should return subscription by ID")
    void shouldReturnSubscriptionById() throws Exception {
        mockMvc.perform(get("/api/subscriptions/{id}", SUB_JOHN_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(SUB_JOHN_ID.toString())))
                .andExpect(jsonPath("$.customerEmail", is("john.doe@example.com")))
                .andExpect(jsonPath("$.monthlyPrice", is(49.99)))
                .andExpect(jsonPath("$.status", is("ACTIVE")));
    }

    @Test
    @Order(3)
    @DisplayName("POST /api/subscriptions - should create subscription")
    void shouldCreateSubscription() throws Exception {
        String requestBody = """
                {
                    "customerEmail": "new.subscriber@example.com",
                    "customerName": "New Subscriber",
                    "productId": "%s",
                    "billingCycleDay": 1
                }
                """.formatted(HEADPHONES_ID);

        mockMvc.perform(post("/api/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerEmail", is("new.subscriber@example.com")))
                .andExpect(jsonPath("$.productId", is(HEADPHONES_ID.toString())))
                .andExpect(jsonPath("$.status", is("ACTIVE")))
                .andExpect(jsonPath("$.monthlyPrice", is(199.99)));
    }

    @Test
    @Order(4)
    @DisplayName("POST /api/subscriptions - should reject subscription to inactive product")
    void shouldRejectSubscriptionToInactiveProduct() throws Exception {
        UUID inactiveId = UUID.fromString("f5eebc99-9c0b-4ef8-bb6d-6bb9bd380a16");
        String requestBody = """
                {
                    "customerEmail": "test@example.com",
                    "customerName": "Test",
                    "productId": "%s",
                    "billingCycleDay": 1
                }
                """.formatted(inactiveId);

        mockMvc.perform(post("/api/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Order(5)
    @DisplayName("POST /api/subscriptions/{id}/cancel - should cancel subscription")
    void shouldCancelSubscription() throws Exception {
        mockMvc.perform(post("/api/subscriptions/{id}/cancel", SUB_JANE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")))
                .andExpect(jsonPath("$.cancelledAt", notNullValue()));
    }

    @Test
    @Order(6)
    @DisplayName("POST /api/subscriptions/{id}/pause - should pause subscription")
    void shouldPauseSubscription() throws Exception {
        mockMvc.perform(post("/api/subscriptions/{id}/pause", SUB_JOHN_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PAUSED")));
    }

    @Test
    @Order(7)
    @DisplayName("POST /api/subscriptions/{id}/resume - should resume subscription")
    void shouldResumeSubscription() throws Exception {
        // First pause it
        mockMvc.perform(post("/api/subscriptions/{id}/pause", SUB_JOHN_ID))
                .andExpect(status().isOk());

        // Then resume
        mockMvc.perform(post("/api/subscriptions/{id}/resume", SUB_JOHN_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ACTIVE")));
    }

    @Test
    @Order(8)
    @DisplayName("GET /api/subscriptions/revenue/total - should return total monthly revenue")
    void shouldReturnTotalMonthlyRevenue() throws Exception {
        mockMvc.perform(get("/api/subscriptions/revenue/total"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", is(299.97)));
    }

    @Test
    @Order(9)
    @DisplayName("Should capture complete API response baseline for migration verification")
    void shouldCaptureCompleteApiBaseline() throws Exception {
        // Subscription list baseline
        String subList = mockMvc.perform(get("/api/subscriptions").param("email", "john.doe@example.com"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Subscription detail baseline
        String subDetail = mockMvc.perform(get("/api/subscriptions/{id}", SUB_JOHN_ID))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Verify all baselines captured
        assertThat(subList).contains("john.doe@example.com");
        assertThat(subDetail).contains("ACTIVE");
    }
}