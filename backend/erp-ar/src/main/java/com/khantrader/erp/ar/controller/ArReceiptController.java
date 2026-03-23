package com.khantrader.erp.ar.controller;

import com.khantrader.erp.ar.dto.ArReceiptDto;
import com.khantrader.erp.ar.dto.CreateArReceiptRequest;
import com.khantrader.erp.ar.service.ArReceiptService;
import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for AR customer receipt management.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ar/receipts")
@Tag(name = "AR - Receipts", description = "Customer receipt creation, approval and posting")
public class ArReceiptController {

    private final ArReceiptService receiptService;

    @GetMapping
    @Operation(summary = "List receipts with optional customer filter")
    @PreAuthorize("hasAuthority('AR_RECEIPT_VIEW')")
    public ApiResponse<PageResponse<ArReceiptDto>> getReceipts(
            @RequestParam Long companyId,
            @RequestParam(required = false) Long customerId,
            Pageable pageable) {
        return ApiResponse.success("Receipts retrieved",
                receiptService.getReceipts(companyId, customerId, pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new customer receipt")
    @PreAuthorize("hasAuthority('AR_RECEIPT_CREATE')")
    public ApiResponse<ArReceiptDto> createReceipt(
            @RequestParam Long companyId,
            @Valid @RequestBody CreateArReceiptRequest request) {
        return ApiResponse.success("Receipt created",
                receiptService.createReceipt(request, companyId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get receipt by ID")
    @PreAuthorize("hasAuthority('AR_RECEIPT_VIEW')")
    public ApiResponse<ArReceiptDto> getReceipt(@PathVariable Long id) {
        return ApiResponse.success("Receipt retrieved", receiptService.getReceipt(id));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve receipt (DRAFT → APPROVED)")
    @PreAuthorize("hasAuthority('AR_RECEIPT_APPROVE')")
    public ApiResponse<ArReceiptDto> approveReceipt(@PathVariable Long id) {
        return ApiResponse.success("Receipt approved", receiptService.approveReceipt(id));
    }

    @PostMapping("/{id}/post")
    @Operation(summary = "Post receipt to GL (APPROVED → POSTED)")
    @PreAuthorize("hasAuthority('AR_RECEIPT_POST')")
    public ApiResponse<ArReceiptDto> postReceipt(@PathVariable Long id) {
        return ApiResponse.success("Receipt posted to GL", receiptService.postReceipt(id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a DRAFT receipt")
    @PreAuthorize("hasAuthority('AR_RECEIPT_CANCEL')")
    public ApiResponse<ArReceiptDto> cancelReceipt(@PathVariable Long id) {
        return ApiResponse.success("Receipt cancelled", receiptService.cancelReceipt(id));
    }
}
