package com.example.modern.billing.api;

import com.example.modern.billing.domain.BillingRecord;
import com.example.modern.billing.service.BillingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Billing", description = "Billing simulation and management")
public class BillingController {

    private final BillingService billingService;

    @GetMapping
    @Operation(summary = "List billing records for a customer")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Successful response")
    })
    public ResponseEntity<Page<BillingRecordDto>> listBilling(
            @Parameter(description = "Customer email") @RequestParam String email,
            @PageableDefault(size = 20) Pageable pageable) {
        log.info("GET /api/billing email={}", email);
        var records = billingService.findBillingByCustomer(email, pageable);
        return ResponseEntity.ok(records.map(BillingRecordDto::from));
    }

    @GetMapping("/pending")
    @Operation(summary = "List pending billing records")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Successful response")
    })
    public ResponseEntity<Page<BillingRecordDto>> listPendingBilling(
            @PageableDefault(size = 20) Pageable pageable) {
        log.info("GET /api/billing/pending");
        var records = billingService.findPendingBillings(pageable);
        return ResponseEntity.ok(records.map(BillingRecordDto::from));
    }

    @PostMapping("/{id}/process")
    @Operation(summary = "Process a pending billing record")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Billing processed"),
        @ApiResponse(responseCode = "404", description = "Billing record not found"),
        @ApiResponse(responseCode = "409", description = "Billing record not in pending state")
    })
    public ResponseEntity<BillingRecordDto> processBilling(
            @Parameter(description = "Billing record UUID") @PathVariable UUID id) {
        log.info("POST /api/billing/{}/process", id);
        var processed = billingService.processBilling(id);
        return ResponseEntity.ok(BillingRecordDto.from(processed));
    }

    @PostMapping("/{id}/fail")
    @Operation(summary = "Mark billing record as failed")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Billing marked as failed"),
        @ApiResponse(responseCode = "404", description = "Billing record not found")
    })
    public ResponseEntity<BillingRecordDto> failBilling(
            @Parameter(description = "Billing record UUID") @PathVariable UUID id,
            @RequestParam String reason) {
        log.info("POST /api/billing/{}/fail reason={}", id, reason);
        var failed = billingService.failBilling(id, reason);
        return ResponseEntity.ok(BillingRecordDto.from(failed));
    }

    public record BillingRecordDto(
            UUID id,
            UUID subscriptionId,
            String customerEmail,
            UUID productId,
            java.math.BigDecimal amount,
            java.time.Instant billingPeriodStart,
            java.time.Instant billingPeriodEnd,
            BillingRecord.BillingStatus status,
            java.time.Instant processedAt,
            java.time.Instant createdAt
    ) {
        public static BillingRecordDto from(BillingRecord record) {
            return new BillingRecordDto(
                    record.getId(),
                    record.getSubscriptionId(),
                    record.getCustomerEmail(),
                    record.getProductId(),
                    record.getAmount(),
                    record.getBillingPeriodStart(),
                    record.getBillingPeriodEnd(),
                    record.getStatus(),
                    record.getProcessedAt(),
                    record.getCreatedAt()
            );
        }
    }
}