package com.khantrader.erp.ar.controller;

import com.khantrader.erp.ar.dto.ArCreditNoteDto;
import com.khantrader.erp.ar.dto.CreateArCreditNoteRequest;
import com.khantrader.erp.ar.service.ArCreditNoteService;
import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * REST controller for AR credit note management.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ar/credit-notes")
@Tag(name = "AR - Credit Notes", description = "Customer credit note issuance and application")
public class ArCreditNoteController {

    private final ArCreditNoteService creditNoteService;

    @GetMapping
    @Operation(summary = "List credit notes with optional customer filter")
    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_VIEW')")
    public ApiResponse<PageResponse<ArCreditNoteDto>> getCreditNotes(
            @RequestParam Long companyId,
            @RequestParam(required = false) Long customerId,
            Pageable pageable) {
        return ApiResponse.success("Credit notes retrieved",
                creditNoteService.getCreditNotes(companyId, customerId, pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new credit note")
    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_CREATE')")
    public ApiResponse<ArCreditNoteDto> createCreditNote(
            @RequestParam Long companyId,
            @Valid @RequestBody CreateArCreditNoteRequest request) {
        return ApiResponse.success("Credit note created",
                creditNoteService.createCreditNote(request, companyId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get credit note by ID")
    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_VIEW')")
    public ApiResponse<ArCreditNoteDto> getCreditNote(@PathVariable Long id) {
        return ApiResponse.success("Credit note retrieved", creditNoteService.getCreditNote(id));
    }

    @PostMapping("/{id}/post")
    @Operation(summary = "Post credit note to GL (DRAFT → POSTED)")
    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_POST')")
    public ApiResponse<ArCreditNoteDto> postCreditNote(@PathVariable Long id) {
        return ApiResponse.success("Credit note posted", creditNoteService.postCreditNote(id));
    }

    @PostMapping("/{id}/apply")
    @Operation(summary = "Apply credit note against an invoice")
    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_APPLY')")
    public ApiResponse<ArCreditNoteDto> applyCreditNote(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        Long invoiceId = Long.valueOf(body.get("invoiceId").toString());
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        return ApiResponse.success("Credit note applied",
                creditNoteService.applyCreditNoteToInvoice(id, invoiceId, amount));
    }
}
