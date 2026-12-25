package com.example.modern.subscriptions.service;

import com.example.modern.catalog.api.ProductDto;
import com.example.modern.catalog.service.CatalogService;
import com.example.modern.subscriptions.domain.Subscription;
import com.example.modern.subscriptions.repository.SubscriptionRepository;
import com.example.modern.subscriptions.events.SubscriptionEvents;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.modulith.events.ApplicationModuleListener;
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
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final CatalogService catalogService;
    private final ApplicationModuleListener eventPublisher;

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

        // Validate product exists and is active via catalog module API
        ProductDto product = catalogService.findProductById(productId);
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

        Subscription saved = subscriptionRepository.save(subscription);

        // Publish event for other modules
        eventPublisher.publishEvent(new SubscriptionEvents.SubscriptionCreated(
                saved.getId(), saved.getCustomerEmail(), saved.getProductId(), saved.getMonthlyPrice()));

        return saved;
    }

    @Transactional
    public Subscription cancelSubscription(UUID id) {
        log.info("Cancelling subscription: {}", id);
        Subscription subscription = findSubscriptionById(id);
        subscription.setStatus(Subscription.SubscriptionStatus.CANCELLED);
        subscription.setCancelledAt(java.time.Instant.now());
        Subscription saved = subscriptionRepository.save(subscription);

        eventPublisher.publishEvent(new SubscriptionEvents.SubscriptionCancelled(
                saved.getId(), saved.getCustomerEmail(), saved.getProductId()));

        return saved;
    }

    @Transactional
    public Subscription pauseSubscription(UUID id) {
        log.info("Pausing subscription: {}", id);
        Subscription subscription = findSubscriptionById(id);
        subscription.setStatus(Subscription.SubscriptionStatus.PAUSED);
        Subscription saved = subscriptionRepository.save(subscription);

        eventPublisher.publishEvent(new SubscriptionEvents.SubscriptionPaused(
                saved.getId(), saved.getCustomerEmail()));

        return saved;
    }

    @Transactional
    public Subscription resumeSubscription(UUID id) {
        log.info("Resuming subscription: {}", id);
        Subscription subscription = findSubscriptionById(id);
        subscription.setStatus(Subscription.SubscriptionStatus.ACTIVE);
        Subscription saved = subscriptionRepository.save(subscription);

        eventPublisher.publishEvent(new SubscriptionEvents.SubscriptionResumed(
                saved.getId(), saved.getCustomerEmail()));

        return saved;
    }

    public List<Subscription> findActiveSubscriptionsByProduct(UUID productId) {
        return subscriptionRepository.findByProductId(productId).stream()
                .filter(s -> s.getStatus() == Subscription.SubscriptionStatus.ACTIVE)
                .toList();
    }

    public long countActiveSubscriptionsByProduct(UUID productId) {
        return subscriptionRepository.countByProductIdAndStatus(productId, Subscription.SubscriptionStatus.ACTIVE);
    }

    // Legacy compatibility method - returns total monthly revenue
    public BigDecimal calculateTotalMonthlyRevenue() {
        log.debug("Calculating total monthly revenue");
        List<Subscription> activeSubs = subscriptionRepository.findByStatus(Subscription.SubscriptionStatus.ACTIVE);
        return activeSubs.stream()
                .map(Subscription::getMonthlyPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}