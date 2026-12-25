package com.example.legacy.controller;

import com.example.legacy.domain.Product;
import com.example.legacy.domain.Subscription;
import com.example.legacy.service.CatalogService;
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

    private final CatalogService catalogService;

    @GetMapping
    @Operation(summary = "List subscriptions for a customer")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Successful response")
    })
    public ResponseEntity<Page<Subscription>> listSubscriptions(
            @Parameter(description = "Customer email") @RequestParam @Email @NotBlank String email,
            @PageableDefault(size = 20) Pageable pageable) {
        log.info("GET /api/subscriptions email={}", email);
        Page<Subscription> subscriptions = catalogService.findSubscriptionsByCustomer(email, pageable);
        return ResponseEntity.ok(subscriptions);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get subscription by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Subscription found"),
        @ApiResponse(responseCode = "404", description = "Subscription not found")
    })
    public ResponseEntity<Subscription> getSubscription(
            @Parameter(description = "Subscription UUID") @PathVariable UUID id) {
        log.info("GET /api/subscriptions/{}", id);
        Subscription subscription = catalogService.findSubscriptionById(id);
        return ResponseEntity.ok(subscription);
    }

    @PostMapping
    @Operation(summary = "Create subscription")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Subscription created"),
        @ApiResponse(responseCode = "400", description = "Invalid input or product inactive"),
        @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<Subscription> createSubscription(
            @Valid @RequestBody CreateSubscriptionRequest request) {
        log.info("POST /api/subscriptions email={} productId={}", request.customerEmail(), request.productId());
        Subscription subscription = catalogService.createSubscription(
                request.customerEmail(),
                request.customerName(),
                request.productId(),
                request.billingCycleDay()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(subscription);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel subscription")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Subscription cancelled"),
        @ApiResponse(responseCode = "404", description = "Subscription not found")
    })
    public ResponseEntity<Subscription> cancelSubscription(
            @Parameter(description = "Subscription UUID") @PathVariable UUID id) {
        log.info("POST /api/subscriptions/{}/cancel", id);
        Subscription cancelled = catalogService.cancelSubscription(id);
        return ResponseEntity.ok(cancelled);
    }

    @PostMapping("/{id}/pause")
    @Operation(summary = "Pause subscription")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Subscription paused"),
        @ApiResponse(responseCode = "404", description = "Subscription not found")
    })
    public ResponseEntity<Subscription> pauseSubscription(
            @Parameter(description = "Subscription UUID") @PathVariable UUID id) {
        log.info("POST /api/subscriptions/{}/pause", id);
        Subscription paused = catalogService.pauseSubscription(id);
        return ResponseEntity.ok(paused);
    }

    @PostMapping("/{id}/resume")
    @Operation(summary = "Resume subscription")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Subscription resumed"),
        @ApiResponse(responseCode = "404", description = "Subscription not found")
    })
    public ResponseEntity<Subscription> resumeSubscription(
            @Parameter(description = "Subscription UUID") @PathVariable UUID id) {
        log.info("POST /api/subscriptions/{}/resume", id);
        Subscription resumed = catalogService.resumeSubscription(id);
        return ResponseEntity.ok(resumed);
    }

    @GetMapping("/revenue/total")
    @Operation(summary = "Get total monthly revenue (legacy business logic)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Total monthly revenue")
    })
    public ResponseEntity<BigDecimal> getTotalMonthlyRevenue() {
        log.info("GET /api/subscriptions/revenue/total");
        BigDecimal revenue = catalogService.calculateTotalMonthlyRevenue();
        return ResponseEntity.ok(revenue);
    }

    @GetMapping("/products/with-subscriptions")
    @Operation(summary = "Get products that have active subscriptions (legacy cross-domain query)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Products with active subscriptions")
    })
    public ResponseEntity<List<Product>> getProductsWithActiveSubscriptions() {
        log.info("GET /api/subscriptions/products/with-subscriptions");
        List<Product> products = catalogService.findProductsWithActiveSubscriptions();
        return ResponseEntity.ok(products);
    }

    public record CreateSubscriptionRequest(
            @Email @NotBlank String customerEmail,
            @NotBlank String customerName,
            @NotNull UUID productId,
            Integer billingCycleDay
    ) {}
}