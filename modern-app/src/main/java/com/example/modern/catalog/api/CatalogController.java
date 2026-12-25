package com.example.modern.catalog.api;

import com.example.modern.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Catalog", description = "Product catalog management")
public class CatalogController {

    private final CatalogService catalogService;

    @GetMapping
    @Operation(summary = "List products", description = "Returns a paginated list of active products, optionally filtered by category")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Successful response",
            content = @Content(schema = @Schema(implementation = Page.class)))
    })
    public ResponseEntity<Page<ProductDto>> listProducts(
            @Parameter(description = "Filter by category (case-insensitive)") @RequestParam(required = false) String category,
            @PageableDefault(size = 20) Pageable pageable) {
        log.info("GET /api/products category={}", category);
        var products = catalogService.findAllProducts(category, pageable);
        return ResponseEntity.ok(products.map(this::toDto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Product found"),
        @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<ProductDto> getProduct(
            @Parameter(description = "Product UUID") @PathVariable UUID id) {
        log.info("GET /api/products/{}", id);
        var product = catalogService.findProductById(id);
        return ResponseEntity.ok(toDto(product));
    }

    @PostMapping
    @Operation(summary = "Create product")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Product created"),
        @ApiResponse(responseCode = "400", description = "Invalid input or duplicate SKU")
    })
    public ResponseEntity<ProductDto> createProduct(@Valid @RequestBody ProductDto productDto) {
        log.info("POST /api/products {}", productDto.getName());
        var product = toEntity(productDto);
        var created = catalogService.createProduct(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update product")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Product updated"),
        @ApiResponse(responseCode = "404", description = "Product not found"),
        @ApiResponse(responseCode = "400", description = "Invalid input")
    })
    public ResponseEntity<ProductDto> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody ProductDto productDto) {
        log.info("PUT /api/products/{}", id);
        var productDetails = toEntity(productDto);
        var updated = catalogService.updateProduct(id, productDetails);
        return ResponseEntity.ok(toDto(updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate product (soft delete)")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Product deactivated"),
        @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<Void> deleteProduct(@PathVariable UUID id) {
        log.info("DELETE /api/products/{}", id);
        catalogService.deactivateProduct(id);
        return ResponseEntity.noContent().build();
    }

    private ProductDto toDto(com.example.modern.catalog.domain.Product product) {
        return ProductDto.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .category(product.getCategory())
                .sku(product.getSku())
                .stockQuantity(product.getStockQuantity())
                .isActive(product.getIsActive())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }

    private com.example.modern.catalog.domain.Product toEntity(ProductDto dto) {
        return com.example.modern.catalog.domain.Product.builder()
                .id(dto.getId())
                .name(dto.getName())
                .description(dto.getDescription())
                .price(dto.getPrice())
                .category(dto.getCategory())
                .sku(dto.getSku())
                .stockQuantity(dto.getStockQuantity())
                .isActive(dto.getIsActive())
                .build();
    }
}