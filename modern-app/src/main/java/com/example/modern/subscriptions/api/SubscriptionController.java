package com.example.modern.subscriptions.api;

import com.example.modern.subscriptions.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Subscriptions", description = "Subscription management")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping
    @Operation(summary = "List subscriptions for a customer")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Successful response")
    })
    public ResponseEntity<Page<SubscriptionDto>> listSubscriptions(
            @Parameter(description = "Customer email") @RequestParam @Email @NotBlank String email,
            @PageableDefault(size = 20) Pageable pageable) {
        log.info("GET /api/subscriptions email={}", email);
        var subscriptions = subscriptionService.findSubscriptionsByCustomer(email, pageable);
        return ResponseEntity.ok(subscriptions.map(SubscriptionDto::from));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get subscription by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Subscription found"),
        @ApiResponse(responseCode = "404", description = "Subscription not found")
    })
    public ResponseEntity<SubscriptionDto> getSubscription(
            @Parameter(description = "Subscription UUID") @PathVariable UUID id) {
        log.info("GET /api/subscriptions/{}", id);
        var subscription = subscriptionService.findSubscriptionById(id);
        return ResponseEntity.ok(SubscriptionDto.from(subscription));
    }

    @PostMapping
    @Operation(summary = "Create subscription")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Subscription created"),
        @ApiResponse(responseCode = "400", description = "Invalid input or product inactive"),
        @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<SubscriptionDto> createSubscription(
            @Valid @RequestBody CreateSubscriptionRequest request) {
        log.info("POST /api/subscriptions email={} productId={}", request.customerEmail(), request.productId());
        var subscription = subscriptionService.createSubscription(
                request.customerEmail(),
                request.customerName(),
                request.productId(),
                request.billingCycleDay()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(SubscriptionDto.from(subscription));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel subscription")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Subscription cancelled"),
        @ApiResponse(responseCode = "404", description = "Subscription not found")
    })
    public ResponseEntity<SubscriptionDto> cancelSubscription(
            @Parameter(description = "Subscription UUID") @PathVariable UUID id) {
        log.info("POST /api/subscriptions/{}/cancel", id);
        var cancelled = subscriptionService.cancelSubscription(id);
        return ResponseEntity.ok(SubscriptionDto.from(cancelled));
    }

    @PostMapping("/{id}/pause")
    @Operation(summary = "Pause subscription")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Subscription paused"),
        @ApiResponse(responseCode = "404", description = "Subscription not found")
    })
    public ResponseEntity<SubscriptionDto> pauseSubscription(
            @Parameter(description = "Subscription UUID") @PathVariable UUID id) {
        log.info("POST /api/subscriptions/{}/pause", id);
        var paused = subscriptionService.pauseSubscription(id);
        return ResponseEntity.ok(SubscriptionDto.from(paused));
    }

    @PostMapping("/{id}/resume")
    @Operation(summary = "Resume subscription")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Subscription resumed"),
        @ApiResponse(responseCode = "404", description = "Subscription not found")
    })
    public ResponseEntity<SubscriptionDto> resumeSubscription(
            @Parameter(description = "Subscription UUID") @PathVariable UUID id) {
        log.info("POST /api/subscriptions/{}/resume", id);
        var resumed = subscriptionService.resumeSubscription(id);
        return ResponseEntity.ok(SubscriptionDto.from(resumed));
    }

    @GetMapping("/revenue/total")
    @Operation(summary = "Get total monthly revenue")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Total monthly revenue")
    })
    public ResponseEntity<BigDecimal> getTotalMonthlyRevenue() {
        log.info("GET /api/subscriptions/revenue/total");
        var revenue = subscriptionService.calculateTotalMonthlyRevenue();
        return ResponseEntity.ok(revenue);
    }

    @GetMapping("/products/with-subscriptions")
    @Operation(summary = "Get products that have active subscriptions")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Products with active subscriptions")
    })
    public ResponseEntity<List<UUID>> getProductsWithActiveSubscriptions() {
        log.info("GET /api/subscriptions/products/with-subscriptions");
        // This is a cross-module query - in a real scenario this would be an API composition
        // For demo purposes, we return product IDs that have active subscriptions
        // The actual product details would be fetched from the catalog module
        return ResponseEntity.ok(List.of()); // Placeholder - would need API composition
    }

    public record CreateSubscriptionRequest(
            @Email @NotBlank String customerEmail,
            @NotBlank String customerName,
            @NotNull UUID productId,
            Integer billingCycleDay
    ) {}
}