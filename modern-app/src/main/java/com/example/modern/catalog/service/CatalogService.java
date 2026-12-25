package com.example.modern.catalog.service;

import com.example.modern.catalog.domain.Product;
import com.example.modern.catalog.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CatalogService {

    private final ProductRepository productRepository;

    public Page<Product> findAllProducts(String category, Pageable pageable) {
        log.debug("Finding products with category: {}", category);
        if (category != null && !category.isBlank()) {
            return productRepository.findActiveByCategory(category, pageable);
        }
        return productRepository.findByIsActiveTrue(pageable);
    }

    public Product findProductById(UUID id) {
        log.debug("Finding product by id: {}", id);
        return productRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Product not found: " + id));
    }

    public Product findProductBySku(String sku) {
        log.debug("Finding product by sku: {}", sku);
        return productRepository.findBySku(sku)
                .orElseThrow(() -> new NoSuchElementException("Product not found with SKU: " + sku));
    }

    @Transactional
    public Product createProduct(Product product) {
        log.info("Creating product: {}", product.getName());
        if (productRepository.existsBySku(product.getSku())) {
            throw new IllegalArgumentException("SKU already exists: " + product.getSku());
        }
        return productRepository.save(product);
    }

    @Transactional
    public Product updateProduct(UUID id, Product productDetails) {
        log.info("Updating product: {}", id);
        Product existing = findProductById(id);
        existing.setName(productDetails.getName());
        existing.setDescription(productDetails.getDescription());
        existing.setPrice(productDetails.getPrice());
        existing.setCategory(productDetails.getCategory());
        existing.setStockQuantity(productDetails.getStockQuantity());
        existing.setActive(productDetails.getIsActive());
        return productRepository.save(existing);
    }

    @Transactional
    public void deactivateProduct(UUID id) {
        log.info("Deactivating product: {}", id);
        Product product = findProductById(id);
        product.setActive(false);
        productRepository.save(product);
    }

    public List<Product> findProductsByIds(Iterable<UUID> ids) {
        return productRepository.findAllById(ids);
    }
}