package com.example.modern.catalog;

import com.example.modern.catalog.domain.Product;
import com.example.modern.catalog.repository.ProductRepository;
import com.example.modern.catalog.service.CatalogService;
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
class CatalogServiceTest {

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
    ProductRepository productRepository;

    @Autowired
    CatalogService catalogService;

    static final UUID JAVA_BOOK_ID = UUID.fromString("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11");
    static final UUID SPRING_BOOK_ID = UUID.fromString("b1eebc99-9c0b-4ef8-bb6d-6bb9bd380a12");
    static final UUID HEADPHONES_ID = UUID.fromString("c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13");
    static final UUID KEYBOARD_ID = UUID.fromString("d3eebc99-9c0b-4ef8-bb6d-6bb9bd380a14");
    static final UUID COFFEE_MAKER_ID = UUID.fromString("e4eebc99-9c0b-4ef8-bb6d-6bb9bd380a15");
    static final UUID INACTIVE_PRODUCT_ID = UUID.fromString("f5eebc99-9c0b-4ef8-bb6d-6bb9bd380a16");

    @Test
    @Order(1)
    @DisplayName("Should load seed data correctly")
    void shouldLoadSeedData() {
        assertThat(productRepository.count()).isEqualTo(6);
    }

    @Test
    @Order(2)
    @DisplayName("Should find all active products")
    void shouldFindAllActiveProducts() {
        var products = catalogService.findAllProducts(null, PageRequest.of(0, 20));
        assertThat(products.getContent()).hasSize(5);
        assertThat(products.getContent()).allMatch(Product::getIsActive);
    }

    @Test
    @Order(3)
    @DisplayName("Should filter products by category")
    void shouldFilterProductsByCategory() {
        var page = catalogService.findAllProducts("BOOKS", PageRequest.of(0, 10));
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getContent()).extracting(Product::getCategory).containsOnly("BOOKS");
    }

    @Test
    @Order(4)
    @DisplayName("Should find product by ID")
    void shouldFindProductById() {
        Product product = catalogService.findProductById(JAVA_BOOK_ID);
        assertThat(product.getName()).isEqualTo("Java Programming Book");
        assertThat(product.getPrice()).isEqualByComparingTo("49.99");
        assertThat(product.getCategory()).isEqualTo("BOOKS");
        assertThat(product.getSku()).isEqualTo("BOOK-JAVA-001");
    }

    @Test
    @Order(5)
    @DisplayName("Should find product by SKU")
    void shouldFindProductBySku() {
        Product product = catalogService.findProductBySku("BOOK-JAVA-001");
        assertThat(product.getId()).isEqualTo(JAVA_BOOK_ID);
    }

    @Test
    @Order(6)
    @DisplayName("Should not find inactive product in active queries")
    void shouldNotFindInactiveProductInActiveQueries() {
        var activeProducts = catalogService.findAllProducts(null, PageRequest.of(0, 20));
        assertThat(activeProducts.getContent()).noneMatch(p -> p.getId().equals(INACTIVE_PRODUCT_ID));

        var byCategory = catalogService.findAllProducts("OTHER", PageRequest.of(0, 10));
        assertThat(byCategory.getContent()).isEmpty();
    }

    @Test
    @Order(7)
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

        Product saved = catalogService.createProduct(newProduct);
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

        assertThatThrownBy(() -> catalogService.createProduct(duplicate))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKU already exists");
    }

    @Test
    @Order(8)
    @DisplayName("Should update product")
    void shouldUpdateProduct() {
        Product updated = catalogService.updateProduct(JAVA_BOOK_ID, Product.builder()
                .name("Updated Java Book")
                .price(new BigDecimal("59.99"))
                .stockQuantity(200)
                .build());

        assertThat(updated.getName()).isEqualTo("Updated Java Book");
        assertThat(updated.getPrice()).isEqualByComparingTo("59.99");
        assertThat(updated.getStockQuantity()).isEqualTo(200);
        // Other fields should remain unchanged
        assertThat(updated.getSku()).isEqualTo("BOOK-JAVA-001");
        assertThat(updated.getCategory()).isEqualTo("BOOKS");
    }

    @Test
    @Order(9)
    @DisplayName("Should deactivate product")
    void shouldDeactivateProduct() {
        catalogService.deactivateProduct(SPRING_BOOK_ID);

        Product deactivated = catalogService.findProductById(SPRING_BOOK_ID);
        assertThat(deactivated.getIsActive()).isFalse();
    }

    @Test
    @Order(10)
    @DisplayName("Should find products by IDs")
    void shouldFindProductsByIds() {
        List<Product> products = catalogService.findProductsByIds(List.of(JAVA_BOOK_ID, HEADPHONES_ID));
        assertThat(products).hasSize(2);
        assertThat(products).extracting(Product::getId).containsExactlyInAnyOrder(JAVA_BOOK_ID, HEADPHONES_ID);
    }
}