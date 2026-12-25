package com.example.legacy;

import com.example.legacy.domain.Product;
import com.example.legacy.domain.Subscription;
import com.example.legacy.repository.ProductRepository;
import com.example.legacy.repository.SubscriptionRepository;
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

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class LegacyApiCharacterizationTest {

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
    MockMvc mockMvc;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    SubscriptionRepository subscriptionRepository;

    static final UUID JAVA_BOOK_ID = UUID.fromString("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11");
    static final UUID SPRING_BOOK_ID = UUID.fromString("b1eebc99-9c0b-4ef8-bb6d-6bb9bd380a12");
    static final UUID HEADPHONES_ID = UUID.fromString("c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13");

    static final UUID SUB_JOHN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID SUB_JANE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    @Order(1)
    @DisplayName("GET /api/products - should return paginated active products")
    void shouldReturnPaginatedProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.totalElements", is(5)))
                .andExpect(jsonPath("$.content[*].isActive", everyItem(is(true))));
    }

    @Test
    @Order(2)
    @DisplayName("GET /api/products?category=BOOKS - should filter by category")
    void shouldFilterProductsByCategory() throws Exception {
        mockMvc.perform(get("/api/products").param("category", "BOOKS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].category", everyItem(is("BOOKS"))));
    }

    @Test
    @Order(3)
    @DisplayName("GET /api/products/{id} - should return product by ID")
    void shouldReturnProductById() throws Exception {
        mockMvc.perform(get("/api/products/{id}", JAVA_BOOK_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(JAVA_BOOK_ID.toString())))
                .andExpect(jsonPath("$.name", is("Java Programming Book")))
                .andExpect(jsonPath("$.price", is(49.99)))
                .andExpect(jsonPath("$.sku", is("BOOK-JAVA-001")));
    }

    @Test
    @Order(4)
    @DisplayName("GET /api/products/{id} - should return 404 for non-existent product")
    void shouldReturn404ForNonExistentProduct() throws Exception {
        UUID randomId = UUID.randomUUID();
        mockMvc.perform(get("/api/products/{id}", randomId))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(5)
    @DisplayName("POST /api/products - should create product")
    void shouldCreateProduct() throws Exception {
        String requestBody = """
                {
                    "name": "Test Product",
                    "description": "Test Description",
                    "price": 29.99,
                    "category": "TEST",
                    "sku": "TEST-API-001",
                    "stockQuantity": 10,
                    "isActive": true
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Test Product")))
                .andExpect(jsonPath("$.sku", is("TEST-API-001")))
                .andExpect(jsonPath("$.id", notNullValue()));
    }

    @Test
    @Order(6)
    @DisplayName("POST /api/products - should reject duplicate SKU")
    void shouldRejectDuplicateSku() throws Exception {
        String requestBody = """
                {
                    "name": "Duplicate",
                    "price": 10.00,
                    "category": "TEST",
                    "sku": "BOOK-JAVA-001",
                    "stockQuantity": 5,
                    "isActive": true
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Order(7)
    @DisplayName("PUT /api/products/{id} - should update product")
    void shouldUpdateProduct() throws Exception {
        String requestBody = """
                {
                    "name": "Updated Java Book",
                    "description": "Updated description",
                    "price": 59.99,
                    "category": "BOOKS",
                    "sku": "BOOK-JAVA-001",
                    "stockQuantity": 200,
                    "isActive": true
                }
                """;

        mockMvc.perform(put("/api/products/{id}", JAVA_BOOK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Updated Java Book")))
                .andExpect(jsonPath("$.price", is(59.99)));
    }

    @Test
    @Order(8)
    @DisplayName("DELETE /api/products/{id} - should soft delete product")
    void shouldSoftDeleteProduct() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", SPRING_BOOK_ID))
                .andExpect(status().isNoContent());

        // Verify product is now inactive
        mockMvc.perform(get("/api/products/{id}", SPRING_BOOK_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive", is(false)));
    }

    @Test
    @Order(9)
    @DisplayName("DELETE /api/products/{id} - should reject deletion when active subscriptions exist")
    void shouldRejectDeletionWithActiveSubscriptions() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", JAVA_BOOK_ID))
                .andExpect(status().isConflict());
    }

    @Test
    @Order(10)
    @DisplayName("GET /api/subscriptions - should return subscriptions for customer")
    void shouldReturnSubscriptionsForCustomer() throws Exception {
        mockMvc.perform(get("/api/subscriptions").param("email", "john.doe@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is(SUB_JOHN_ID.toString())))
                .andExpect(jsonPath("$.content[0].customerEmail", is("john.doe@example.com")));
    }

    @Test
    @Order(11)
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
    @Order(12)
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
    @Order(13)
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
    @Order(14)
    @DisplayName("POST /api/subscriptions/{id}/cancel - should cancel subscription")
    void shouldCancelSubscription() throws Exception {
        mockMvc.perform(post("/api/subscriptions/{id}/cancel", SUB_JANE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")))
                .andExpect(jsonPath("$.cancelledAt", notNullValue()));
    }

    @Test
    @Order(15)
    @DisplayName("POST /api/subscriptions/{id}/pause - should pause subscription")
    void shouldPauseSubscription() throws Exception {
        mockMvc.perform(post("/api/subscriptions/{id}/pause", SUB_JOHN_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PAUSED")));
    }

    @Test
    @Order(16)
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
    @Order(17)
    @DisplayName("GET /api/subscriptions/revenue/total - should return total monthly revenue")
    void shouldReturnTotalMonthlyRevenue() throws Exception {
        mockMvc.perform(get("/api/subscriptions/revenue/total"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", is(49.99 + 49.99 + 199.99))); // 3 active subs
    }

    @Test
    @Order(18)
    @DisplayName("GET /api/subscriptions/products/with-subscriptions - should return products with active subscriptions")
    void shouldReturnProductsWithActiveSubscriptions() throws Exception {
        mockMvc.perform(get("/api/subscriptions/products/with-subscriptions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder(
                        JAVA_BOOK_ID.toString(),
                        HEADPHONES_ID.toString(),
                        UUID.fromString("d3eebc99-9c0b-4ef8-bb6d-6bb9bd380a14").toString()
                )));
    }

    @Test
    @Order(19)
    @DisplayName("Should capture complete API response baseline for migration verification")
    void shouldCaptureCompleteApiBaseline() throws Exception {
        // Product list baseline
        String productList = mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Product detail baseline
        String productDetail = mockMvc.perform(get("/api/products/{id}", JAVA_BOOK_ID))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Subscription list baseline
        String subList = mockMvc.perform(get("/api/subscriptions").param("email", "john.doe@example.com"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Subscription detail baseline
        String subDetail = mockMvc.perform(get("/api/subscriptions/{id}", SUB_JOHN_ID))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Verify all baselines captured
        assertThat(productList).contains("Java Programming Book");
        assertThat(productDetail).contains("49.99");
        assertThat(subList).contains("john.doe@example.com");
        assertThat(subDetail).contains("ACTIVE");
    }
}