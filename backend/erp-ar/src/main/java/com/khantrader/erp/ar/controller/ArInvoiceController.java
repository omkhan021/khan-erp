package com.khantrader.erp.ar.controller;

import com.khantrader.erp.ar.dto.ArInvoiceDto;
import com.khantrader.erp.ar.dto.ArInvoiceSummaryDto;
import com.khantrader.erp.ar.dto.CreateArInvoiceRequest;
import com.khantrader.erp.ar.entity.ArInvoiceStatus;
import com.khantrader.erp.ar.service.ArInvoiceService;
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
 * REST controller for AR customer invoice lifecycle management.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ar/invoices")
@Tag(name = "AR - Invoices", description = "Customer invoice creation, approval and posting")
public class ArInvoiceController {

    private final ArInvoiceService invoiceService;

    @GetMapping
    @Operation(summary = "List invoices with optional filters")
    @PreAuthorize("hasAuthority('AR_INVOICE_VIEW')")
    public ApiResponse<PageResponse<ArInvoiceSummaryDto>> getInvoices(
            @RequestParam Long companyId,
            @RequestParam(required = false) ArInvoiceStatus status,
            @RequestParam(required = false) Long customerId,
            Pageable pageable) {
        return ApiResponse.success("Invoices retrieved",
                invoiceService.getInvoices(companyId, status, customerId, pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new AR invoice")
    @PreAuthorize("hasAuthority('AR_INVOICE_CREATE')")
    public ApiResponse<ArInvoiceDto> createInvoice(
            @RequestParam Long companyId,
            @Valid @RequestBody CreateArInvoiceRequest request) {
        return ApiResponse.success("Invoice created",
                invoiceService.createInvoice(request, companyId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get AR invoice by ID")
    @PreAuthorize("hasAuthority('AR_INVOICE_VIEW')")
    public ApiResponse<ArInvoiceDto> getInvoice(@PathVariable Long id) {
        return ApiResponse.success("Invoice retrieved", invoiceService.getInvoice(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a DRAFT invoice")
    @PreAuthorize("hasAuthority('AR_INVOICE_UPDATE')")
    public ApiResponse<ArInvoiceDto> updateInvoice(
            @PathVariable Long id,
            @Valid @RequestBody CreateArInvoiceRequest request) {
        return ApiResponse.success("Invoice updated", invoiceService.updateInvoice(id, request));
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit invoice for approval (DRAFT → SUBMITTED)")
    @PreAuthorize("hasAuthority('AR_INVOICE_SUBMIT')")
    public ApiResponse<ArInvoiceDto> submitInvoice(@PathVariable Long id) {
        return ApiResponse.success("Invoice submitted", invoiceService.submitInvoice(id));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve invoice (SUBMITTED → APPROVED)")
    @PreAuthorize("hasAuthority('AR_INVOICE_APPROVE')")
    public ApiResponse<ArInvoiceDto> approveInvoice(@PathVariable Long id) {
        return ApiResponse.success("Invoice approved", invoiceService.approveInvoice(id));
    }

    @PostMapping("/{id}/post")
    @Operation(summary = "Post invoice to GL (APPROVED → POSTED)")
    @PreAuthorize("hasAuthority('AR_INVOICE_POST')")
    public ApiResponse<ArInvoiceDto> postInvoice(@PathVariable Long id) {
        return ApiResponse.success("Invoice posted to GL", invoiceService.postInvoice(id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a DRAFT or SUBMITTED invoice")
    @PreAuthorize("hasAuthority('AR_INVOICE_CANCEL')")
    public ApiResponse<ArInvoiceDto> cancelInvoice(@PathVariable Long id) {
        return ApiResponse.success("Invoice cancelled", invoiceService.cancelInvoice(id));
    }
}
