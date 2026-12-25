package com.example.modern.subscriptions.api;

import com.example.modern.subscriptions.domain.Subscription;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Subscription representation")
public class SubscriptionDto {

    @Schema(description = "Subscription unique identifier", example = "11111111-1111-1111-1111-111111111111")
    private UUID id;

    @Email
    @NotBlank
    @Schema(description = "Customer email", example = "john.doe@example.com")
    private String customerEmail;

    @NotBlank
    @Schema(description = "Customer name", example = "John Doe")
    private String customerName;

    @NotNull
    @Schema(description = "Product ID", example = "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11")
    private UUID productId;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = false)
    @Schema(description = "Monthly price", example = "49.99")
    private BigDecimal monthlyPrice;

    @Schema(description = "Subscription status", example = "ACTIVE")
    private SubscriptionStatus status = SubscriptionStatus.ACTIVE;

    @Min(1)
    @Max(31)
    @Schema(description = "Billing cycle day of month", example = "1")
    private Integer billingCycleDay = 1;

    @Schema(description = "Creation timestamp", example = "2024-02-01T10:00:00Z")
    private Instant createdAt;

    @Schema(description = "Last update timestamp", example = "2024-02-01T10:00:00Z")
    private Instant updatedAt;

    @Schema(description = "Cancellation timestamp", example = "2024-03-01T10:00:00Z")
    private Instant cancelledAt;

    public enum SubscriptionStatus {
        ACTIVE, PAUSED, CANCELLED, EXPIRED
    }

    public static SubscriptionDto from(Subscription subscription) {
        return SubscriptionDto.builder()
                .id(subscription.getId())
                .customerEmail(subscription.getCustomerEmail())
                .customerName(subscription.getCustomerName())
                .productId(subscription.getProductId())
                .monthlyPrice(subscription.getMonthlyPrice())
                .status(SubscriptionStatus.valueOf(subscription.getStatus().name()))
                .billingCycleDay(subscription.getBillingCycleDay())
                .createdAt(subscription.getCreatedAt())
                .updatedAt(subscription.getUpdatedAt())
                .cancelledAt(subscription.getCancelledAt())
                .build();
    }
}