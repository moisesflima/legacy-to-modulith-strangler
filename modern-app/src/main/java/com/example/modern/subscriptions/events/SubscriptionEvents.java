package com.example.modern.subscriptions.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

public class SubscriptionEvents {

    private SubscriptionEvents() {}

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscriptionCreated {
        private UUID subscriptionId;
        private String customerEmail;
        private UUID productId;
        private BigDecimal monthlyPrice;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscriptionCancelled {
        private UUID subscriptionId;
        private String customerEmail;
        private UUID productId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscriptionPaused {
        private UUID subscriptionId;
        private String customerEmail;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscriptionResumed {
        private UUID subscriptionId;
        private String customerEmail;
    }
}