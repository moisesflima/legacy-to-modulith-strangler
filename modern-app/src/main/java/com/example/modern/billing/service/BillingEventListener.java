package com.example.modern.billing.service;

import com.example.modern.billing.events.BillingEvents;
import com.example.modern.subscriptions.events.SubscriptionEvents;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class BillingEventListener {

    private final BillingService billingService;

    @ApplicationModuleListener
    @Transactional
    public void onSubscriptionCreated(SubscriptionEvents.SubscriptionCreated event) {
        log.info("Received SubscriptionCreated event: {}", event.subscriptionId());
        billingService.handleSubscriptionCreated(event);
    }

    @ApplicationModuleListener
    @Transactional
    public void onSubscriptionCancelled(SubscriptionEvents.SubscriptionCancelled event) {
        log.info("Received SubscriptionCancelled event: {}", event.subscriptionId());
        billingService.handleSubscriptionCancelled(event);
    }
}