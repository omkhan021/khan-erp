package com.khantrader.erp.ap.controller;

import com.khantrader.erp.ap.dto.ApPaymentDto;
import com.khantrader.erp.ap.dto.CreateApPaymentRequest;
import com.khantrader.erp.ap.service.ApPaymentService;
import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for AP vendor payment management.
 *
 * <p>Handles payment creation, approval, GL posting, and cancellation.
 * Payments can be allocated against one or more open invoices at creation time.</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/ap/payments")
@RequiredArgsConstructor
@Tag(name = "AP - Payments", description = "Vendor payment management for Accounts Payable")
public class ApPaymentController {

    private final ApPaymentService paymentService;

    @GetMapping
    @Operation(summary = "List payments with optional supplier filter")
    @PreAuthorize("hasAuthority('AP_PAYMENT_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<ApPaymentDto>>> getPayments(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Optional supplier ID filter")
            @RequestParam(required = false) Long supplierId,
            @PageableDefault(size = 20, sort = "paymentDate") Pageable pageable) {

        PageResponse<ApPaymentDto> page = paymentService.getPayments(companyId, supplierId, pageable);
        return ResponseEntity.ok(ApiResponse.success("Payments retrieved", page));
    }

    @PostMapping
    @Operation(summary = "Create a new payment in DRAFT status")
    @PreAuthorize("hasAuthority('AP_PAYMENT_CREATE')")
    public ResponseEntity<ApiResponse<ApPaymentDto>> createPayment(
            @Valid @RequestBody CreateApPaymentRequest req,
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId) {

        ApPaymentDto dto = paymentService.createPayment(req, companyId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment created", dto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a payment by ID")
    @PreAuthorize("hasAuthority('AP_PAYMENT_VIEW')")
    public ResponseEntity<ApiResponse<ApPaymentDto>> getPayment(
            @Parameter(description = "Payment ID", required = true)
            @PathVariable Long id) {

        return ResponseEntity.ok(ApiResponse.success("Payment retrieved", paymentService.getPayment(id)));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a DRAFT payment")
    @PreAuthorize("hasAuthority('AP_PAYMENT_APPROVE')")
    public ResponseEntity<ApiResponse<ApPaymentDto>> approvePayment(
            @Parameter(description = "Payment ID", required = true)
            @PathVariable Long id) {

        ApPaymentDto dto = paymentService.approvePayment(id);
        return ResponseEntity.ok(ApiResponse.success("Payment approved", dto));
    }

    @PostMapping("/{id}/post")
    @Operation(summary = "Post an APPROVED payment to the GL and update invoice balances")
    @PreAuthorize("hasAuthority('AP_PAYMENT_POST')")
    public ResponseEntity<ApiResponse<ApPaymentDto>> postPayment(
            @Parameter(description = "Payment ID", required = true)
            @PathVariable Long id) {

        ApPaymentDto dto = paymentService.postPayment(id);
        return ResponseEntity.ok(ApiResponse.success("Payment posted to GL", dto));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a DRAFT payment")
    @PreAuthorize("hasAuthority('AP_PAYMENT_CREATE')")
    public ResponseEntity<ApiResponse<ApPaymentDto>> cancelPayment(
            @Parameter(description = "Payment ID", required = true)
            @PathVariable Long id) {

        ApPaymentDto dto = paymentService.cancelPayment(id);
        return ResponseEntity.ok(ApiResponse.success("Payment cancelled", dto));
    }
}
