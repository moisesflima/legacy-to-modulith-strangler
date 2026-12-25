package com.example.modern.catalog;

import com.example.modern.catalog.domain.Product;
import com.example.modern.catalog.repository.ProductRepository;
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
class CatalogControllerTest {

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
    ProductRepository productRepository;

    static final UUID JAVA_BOOK_ID = UUID.fromString("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11");
    static final UUID SPRING_BOOK_ID = UUID.fromString("b1eebc99-9c0b-4ef8-bb6d-6bb9bd380a12");
    static final UUID HEADPHONES_ID = UUID.fromString("c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13");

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
    @DisplayName("DELETE /api/products/{id} - should deactivate product")
    void shouldDeactivateProduct() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", SPRING_BOOK_ID))
                .andExpect(status().isNoContent());

        // Verify product is now inactive
        mockMvc.perform(get("/api/products/{id}", SPRING_BOOK_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive", is(false)));
    }

    @Test
    @Order(9)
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

        // Verify all baselines captured
        assertThat(productList).contains("Java Programming Book");
        assertThat(productDetail).contains("49.99");
    }
}