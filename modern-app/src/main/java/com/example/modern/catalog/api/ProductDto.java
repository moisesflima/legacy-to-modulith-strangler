package com.example.modern.catalog.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Product representation")
public class ProductDto {

    @Schema(description = "Product unique identifier", example = "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11")
    private UUID id;

    @NotBlank
    @Size(max = 200)
    @Schema(description = "Product name", example = "Java Programming Book")
    private String name;

    @Size(max = 1000)
    @Schema(description = "Product description", example = "Comprehensive guide to Java 21")
    private String description;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = false)
    @Schema(description = "Product price", example = "49.99")
    private BigDecimal price;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "Product category", example = "BOOKS")
    private String category;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "Stock Keeping Unit", example = "BOOK-JAVA-001")
    private String sku;

    @Min(0)
    @Schema(description = "Available stock quantity", example = "100")
    private Integer stockQuantity = 0;

    @Schema(description = "Whether the product is active", example = "true")
    private Boolean isActive = true;

    @Schema(description = "Creation timestamp", example = "2024-01-15T10:00:00Z")
    private java.time.Instant createdAt;

    @Schema(description = "Last update timestamp", example = "2024-01-15T10:00:00Z")
    private java.time.Instant updatedAt;
}