package com.example.modern.catalog.events;

import com.example.modern.catalog.domain.Product;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

public class CatalogEvents {

    private CatalogEvents() {}

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductCreated {
        private UUID productId;
        private String name;
        private String sku;
        private String category;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductUpdated {
        private UUID productId;
        private String name;
        private String sku;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductDeactivated {
        private UUID productId;
        private String sku;
    }

    // Factory methods for convenience
    public static ProductCreated from(Product product) {
        return new ProductCreated(product.getId(), product.getName(), product.getSku(), product.getCategory());
    }
}