package com.khantrader.erp.ap.controller;

import com.khantrader.erp.ap.dto.ApInvoiceDto;
import com.khantrader.erp.ap.dto.ApInvoiceSummaryDto;
import com.khantrader.erp.ap.dto.CreateApInvoiceRequest;
import com.khantrader.erp.ap.entity.ApInvoiceStatus;
import com.khantrader.erp.ap.service.ApInvoiceService;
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

import java.util.Map;

/**
 * REST controller for AP invoice lifecycle management.
 *
 * <p>Covers creation, update, workflow transitions (submit → approve → post),
 * cancellation, and audit trail retrieval for vendor invoices.</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/ap/invoices")
@RequiredArgsConstructor
@Tag(name = "AP - Invoices", description = "Vendor invoice management for Accounts Payable")
public class ApInvoiceController {

    private final ApInvoiceService invoiceService;

    @GetMapping
    @Operation(summary = "List invoices with optional filters by status and supplier")
    @PreAuthorize("hasAuthority('AP_INVOICE_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<ApInvoiceSummaryDto>>> getInvoices(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Optional invoice status filter")
            @RequestParam(required = false) ApInvoiceStatus status,
            @Parameter(description = "Optional supplier ID filter")
            @RequestParam(required = false) Long supplierId,
            @PageableDefault(size = 20, sort = "invoiceDate") Pageable pageable) {

        PageResponse<ApInvoiceSummaryDto> page =
                invoiceService.getInvoices(companyId, status, supplierId, pageable);
        return ResponseEntity.ok(ApiResponse.success("Invoices retrieved", page));
    }

    @PostMapping
    @Operation(summary = "Create a new AP invoice in DRAFT status")
    @PreAuthorize("hasAuthority('AP_INVOICE_CREATE')")
    public ResponseEntity<ApiResponse<ApInvoiceDto>> createInvoice(
            @Valid @RequestBody CreateApInvoiceRequest req,
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId) {

        ApInvoiceDto dto = invoiceService.createInvoice(req, companyId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Invoice created", dto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an AP invoice by ID")
    @PreAuthorize("hasAuthority('AP_INVOICE_VIEW')")
    public ResponseEntity<ApiResponse<ApInvoiceDto>> getInvoice(
            @Parameter(description = "Invoice ID", required = true)
            @PathVariable Long id) {

        return ResponseEntity.ok(ApiResponse.success("Invoice retrieved", invoiceService.getInvoice(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a DRAFT invoice")
    @PreAuthorize("hasAuthority('AP_INVOICE_EDIT')")
    public ResponseEntity<ApiResponse<ApInvoiceDto>> updateInvoice(
            @Parameter(description = "Invoice ID", required = true)
            @PathVariable Long id,
            @Valid @RequestBody CreateApInvoiceRequest req) {

        ApInvoiceDto dto = invoiceService.updateInvoice(id, req);
        return ResponseEntity.ok(ApiResponse.success("Invoice updated", dto));
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit a DRAFT invoice for approval")
    @PreAuthorize("hasAuthority('AP_INVOICE_CREATE')")
    public ResponseEntity<ApiResponse<ApInvoiceDto>> submitInvoice(
            @Parameter(description = "Invoice ID", required = true)
            @PathVariable Long id) {

        ApInvoiceDto dto = invoiceService.submitInvoice(id);
        return ResponseEntity.ok(ApiResponse.success("Invoice submitted for approval", dto));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a SUBMITTED invoice")
    @PreAuthorize("hasAuthority('AP_INVOICE_APPROVE')")
    public ResponseEntity<ApiResponse<ApInvoiceDto>> approveInvoice(
            @Parameter(description = "Invoice ID", required = true)
            @PathVariable Long id) {

        ApInvoiceDto dto = invoiceService.approveInvoice(id);
        return ResponseEntity.ok(ApiResponse.success("Invoice approved", dto));
    }

    @PostMapping("/{id}/post")
    @Operation(summary = "Post an APPROVED invoice to the GL")
    @PreAuthorize("hasAuthority('AP_INVOICE_POST')")
    public ResponseEntity<ApiResponse<ApInvoiceDto>> postInvoice(
            @Parameter(description = "Invoice ID", required = true)
            @PathVariable Long id) {

        ApInvoiceDto dto = invoiceService.postInvoice(id);
        return ResponseEntity.ok(ApiResponse.success("Invoice posted to GL", dto));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a DRAFT or SUBMITTED invoice")
    @PreAuthorize("hasAuthority('AP_INVOICE_EDIT')")
    public ResponseEntity<ApiResponse<ApInvoiceDto>> cancelInvoice(
            @Parameter(description = "Invoice ID", required = true)
            @PathVariable Long id,
            @Parameter(description = "Cancellation reason", required = true)
            @RequestParam String reason) {

        ApInvoiceDto dto = invoiceService.cancelInvoice(id, reason);
        return ResponseEntity.ok(ApiResponse.success("Invoice cancelled", dto));
    }

    @GetMapping("/{id}/audit-trail")
    @Operation(summary = "Get the full audit trail for an invoice")
    @PreAuthorize("hasAuthority('AP_INVOICE_VIEW')")
    public ResponseEntity<ApiResponse<ApInvoiceDto>> getAuditTrail(
            @Parameter(description = "Invoice ID", required = true)
            @PathVariable Long id) {

        // Returns the full invoice DTO including all workflow timestamps (approvedAt, postedAt, etc.)
        return ResponseEntity.ok(ApiResponse.success("Invoice audit trail retrieved",
                invoiceService.getInvoice(id)));
    }
}
