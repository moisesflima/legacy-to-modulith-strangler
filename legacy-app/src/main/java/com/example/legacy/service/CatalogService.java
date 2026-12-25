package com.example.legacy.service;

import com.example.legacy.domain.Product;
import com.example.legacy.domain.Subscription;
import com.example.legacy.repository.ProductRepository;
import com.example.legacy.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CatalogService {

    private final ProductRepository productRepository;
    private final SubscriptionRepository subscriptionRepository;

    // Product operations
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
    public void deleteProduct(UUID id) {
        log.info("Deleting product: {}", id);
        Product product = findProductById(id);
        // Legacy behavior: check for active subscriptions before deleting
        long activeSubs = subscriptionRepository.countByProductIdAndStatus(id, Subscription.SubscriptionStatus.ACTIVE);
        if (activeSubs > 0) {
            throw new IllegalStateException("Cannot delete product with active subscriptions: " + activeSubs);
        }
        product.setActive(false);
        productRepository.save(product);
    }

    // Subscription operations - intentionally mixed in same service (legacy coupling)
    public Page<Subscription> findSubscriptionsByCustomer(String email, Pageable pageable) {
        log.debug("Finding subscriptions for customer: {}", email);
        return subscriptionRepository.findByCustomerEmail(email, pageable);
    }

    public Subscription findSubscriptionById(UUID id) {
        log.debug("Finding subscription by id: {}", id);
        return subscriptionRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Subscription not found: " + id));
    }

    @Transactional
    public Subscription createSubscription(String customerEmail, String customerName, UUID productId, Integer billingCycleDay) {
        log.info("Creating subscription for customer: {} product: {}", customerEmail, productId);
        Product product = findProductById(productId);
        if (!product.getIsActive()) {
            throw new IllegalStateException("Cannot subscribe to inactive product: " + productId);
        }

        Subscription subscription = Subscription.builder()
                .customerEmail(customerEmail)
                .customerName(customerName)
                .productId(productId)
                .monthlyPrice(product.getPrice())
                .billingCycleDay(billingCycleDay != null ? billingCycleDay : 1)
                .status(Subscription.SubscriptionStatus.ACTIVE)
                .build();

        return subscriptionRepository.save(subscription);
    }

    @Transactional
    public Subscription cancelSubscription(UUID id) {
        log.info("Cancelling subscription: {}", id);
        Subscription subscription = findSubscriptionById(id);
        subscription.setStatus(Subscription.SubscriptionStatus.CANCELLED);
        subscription.setCancelledAt(java.time.Instant.now());
        return subscriptionRepository.save(subscription);
    }

    @Transactional
    public Subscription pauseSubscription(UUID id) {
        log.info("Pausing subscription: {}", id);
        Subscription subscription = findSubscriptionById(id);
        subscription.setStatus(Subscription.SubscriptionStatus.PAUSED);
        return subscriptionRepository.save(subscription);
    }

    @Transactional
    public Subscription resumeSubscription(UUID id) {
        log.info("Resuming subscription: {}", id);
        Subscription subscription = findSubscriptionById(id);
        subscription.setStatus(Subscription.SubscriptionStatus.ACTIVE);
        return subscriptionRepository.save(subscription);
    }

    // Legacy business logic that mixes catalog and subscription concerns
    @Transactional
    public BigDecimal calculateTotalMonthlyRevenue() {
        log.debug("Calculating total monthly revenue");
        List<Subscription> activeSubs = subscriptionRepository.findByStatus(Subscription.SubscriptionStatus.ACTIVE);
        return activeSubs.stream()
                .map(Subscription::getMonthlyPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public List<Product> findProductsWithActiveSubscriptions() {
        log.debug("Finding products with active subscriptions");
        List<Subscription> activeSubs = subscriptionRepository.findByStatus(Subscription.SubscriptionStatus.ACTIVE);
        List<UUID> productIds = activeSubs.stream()
                .map(Subscription::getProductId)
                .distinct()
                .toList();
        return productRepository.findAllById(productIds);
    }
}