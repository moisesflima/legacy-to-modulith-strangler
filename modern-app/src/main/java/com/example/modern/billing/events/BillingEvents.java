package com.example.modern.billing.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

public class BillingEvents {

    private BillingEvents() {}

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BillingCreated {
        private UUID billingId;
        private UUID subscriptionId;
        private BigDecimal amount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BillingProcessed {
        private UUID billingId;
        private UUID subscriptionId;
        private BigDecimal amount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BillingFailed {
        private UUID billingId;
        private UUID subscriptionId;
        private String reason;
    }
}