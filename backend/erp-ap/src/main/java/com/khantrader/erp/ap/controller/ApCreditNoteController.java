package com.khantrader.erp.ap.controller;

import com.khantrader.erp.ap.dto.ApCreditNoteDto;
import com.khantrader.erp.ap.dto.CreateApCreditNoteRequest;
import com.khantrader.erp.ap.service.ApCreditNoteService;
import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * REST controller for AP supplier credit note management.
 *
 * <p>Supports creating credit notes, posting them to the GL, and applying them
 * against outstanding invoices to reduce balances.</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/ap/credit-notes")
@RequiredArgsConstructor
@Tag(name = "AP - Credit Notes", description = "Supplier credit note management for Accounts Payable")
public class ApCreditNoteController {

    private final ApCreditNoteService creditNoteService;

    @GetMapping
    @Operation(summary = "List credit notes with optional supplier filter")
    public ResponseEntity<ApiResponse<PageResponse<ApCreditNoteDto>>> getCreditNotes(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Optional supplier ID filter")
            @RequestParam(required = false) Long supplierId,
            @PageableDefault(size = 20, sort = "creditNoteDate") Pageable pageable) {

        return ResponseEntity.ok(ApiResponse.success("Credit notes retrieved",
                PageResponse.of(creditNoteService.getCreditNotes(companyId, supplierId, pageable))));
    }

    @PostMapping
    @Operation(summary = "Create a new credit note in DRAFT status")
    public ResponseEntity<ApiResponse<ApCreditNoteDto>> createCreditNote(
            @Valid @RequestBody CreateApCreditNoteRequest req,
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId) {

        ApCreditNoteDto dto = creditNoteService.createCreditNote(req, companyId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Credit note created", dto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a credit note by ID")
    public ResponseEntity<ApiResponse<ApCreditNoteDto>> getCreditNote(
            @Parameter(description = "Credit note ID", required = true)
            @PathVariable Long id) {

        return ResponseEntity.ok(ApiResponse.success("Credit note retrieved",
                creditNoteService.getCreditNote(id)));
    }

    @PostMapping("/{id}/post")
    @Operation(summary = "Post a DRAFT credit note to the GL")
    public ResponseEntity<ApiResponse<ApCreditNoteDto>> postCreditNote(
            @Parameter(description = "Credit note ID", required = true)
            @PathVariable Long id) {

        ApCreditNoteDto dto = creditNoteService.postCreditNote(id);
        return ResponseEntity.ok(ApiResponse.success("Credit note posted to GL", dto));
    }

    @PostMapping("/{id}/apply")
    @Operation(summary = "Apply a POSTED credit note against an invoice")
    public ResponseEntity<ApiResponse<Void>> applyCreditNote(
            @Parameter(description = "Credit note ID", required = true)
            @PathVariable Long id,
            @RequestBody ApplyCreditNoteRequest body) {

        creditNoteService.applyCreditNoteToInvoice(id, body.invoiceId(), body.amount());
        return ResponseEntity.ok(ApiResponse.success("Credit note applied to invoice"));
    }

    /**
     * Request body for applying a credit note to an invoice.
     */
    public record ApplyCreditNoteRequest(
            @NotNull(message = "Invoice ID is required") Long invoiceId,
            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be positive") BigDecimal amount
    ) {}
}
