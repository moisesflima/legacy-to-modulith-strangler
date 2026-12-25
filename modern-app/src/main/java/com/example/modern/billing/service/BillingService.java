package com.example.modern.billing.service;

import com.example.modern.billing.domain.BillingRecord;
import com.example.modern.billing.repository.BillingRecordRepository;
import com.example.modern.subscriptions.events.SubscriptionEvents;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class BillingService {

    private final BillingRecordRepository billingRecordRepository;
    private final ApplicationModuleListener eventPublisher;

    public Page<BillingRecord> findBillingByCustomer(String email, Pageable pageable) {
        return billingRecordRepository.findByCustomerEmail(email, pageable);
    }

    public Page<BillingRecord> findPendingBillings(Pageable pageable) {
        return billingRecordRepository.findByStatus(BillingRecord.BillingStatus.PENDING, pageable);
    }

    @Transactional
    public BillingRecord createBillingRecord(UUID subscriptionId, String customerEmail, UUID productId,
                                             BigDecimal amount, Instant periodStart, Instant periodEnd) {
        log.info("Creating billing record for subscription: {}", subscriptionId);

        BillingRecord record = BillingRecord.builder()
                .subscriptionId(subscriptionId)
                .customerEmail(customerEmail)
                .productId(productId)
                .amount(amount)
                .billingPeriodStart(periodStart)
                .billingPeriodEnd(periodEnd)
                .status(BillingRecord.BillingStatus.PENDING)
                .build();

        return billingRecordRepository.save(record);
    }

    @Transactional
    public BillingRecord processBilling(UUID billingRecordId) {
        log.info("Processing billing record: {}", billingRecordId);
        BillingRecord record = billingRecordRepository.findById(billingRecordId)
                .orElseThrow(() -> new IllegalArgumentException("Billing record not found: " + billingRecordId));

        // Simulate payment processing
        // In reality, this would call a payment gateway
        record.setStatus(BillingRecord.BillingStatus.PROCESSED);
        record.setProcessedAt(Instant.now());

        BillingRecord saved = billingRecordRepository.save(record);

        eventPublisher.publishEvent(new BillingEvents.BillingProcessed(
                saved.getId(), saved.getSubscriptionId(), saved.getAmount()));

        return saved;
    }

    @Transactional
    public BillingRecord failBilling(UUID billingRecordId, String reason) {
        log.warn("Failing billing record: {} reason: {}", billingRecordId, reason);
        BillingRecord record = billingRecordRepository.findById(billingRecordId)
                .orElseThrow(() -> new IllegalArgumentException("Billing record not found: " + billingRecordId));

        record.setStatus(BillingRecord.BillingStatus.FAILED);
        record.setProcessedAt(Instant.now());

        return billingRecordRepository.save(record);
    }

    // Event handler for subscription events
    @Transactional
    public void handleSubscriptionCreated(SubscriptionEvents.SubscriptionCreated event) {
        log.info("Handling subscription created event: {}", event.subscriptionId());
        // Create initial billing record for the new subscription
        Instant now = Instant.now();
        Instant periodEnd = now.plusSeconds(30 * 24 * 60 * 60); // 30 days

        createBillingRecord(
                event.subscriptionId(),
                event.customerEmail(),
                event.productId(),
                event.monthlyPrice(),
                now,
                periodEnd
        );
    }

    @Transactional
    public void handleSubscriptionCancelled(SubscriptionEvents.SubscriptionCancelled event) {
        log.info("Handling subscription cancelled event: {}", event.subscriptionId());
        // Cancel pending billings for this subscription
        var pendingBillings = billingRecordRepository.findBySubscriptionId(event.subscriptionId())
                .stream()
                .filter(b -> b.getStatus() == BillingRecord.BillingStatus.PENDING)
                .toList();

        for (BillingRecord billing : pendingBillings) {
            billing.setStatus(BillingRecord.BillingStatus.REFUNDED);
            billing.setProcessedAt(Instant.now());
            billingRecordRepository.save(billing);
        }
    }
}