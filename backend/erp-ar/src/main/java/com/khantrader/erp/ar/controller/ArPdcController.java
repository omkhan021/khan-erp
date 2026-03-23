package com.khantrader.erp.ar.controller;

import com.khantrader.erp.ar.dto.ArPdcDto;
import com.khantrader.erp.ar.dto.CreateArPdcRequest;
import com.khantrader.erp.ar.entity.ArPdcStatus;
import com.khantrader.erp.ar.service.ArPdcService;
import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * REST controller for AR post-dated cheque (PDC) management.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ar/pdc")
@Tag(name = "AR - PDC", description = "Post-dated cheque receipt tracking and processing")
public class ArPdcController {

    private final ArPdcService pdcService;

    @GetMapping
    @Operation(summary = "List PDCs with optional status filter")
    @PreAuthorize("hasAuthority('AR_PDC_VIEW')")
    public ApiResponse<PageResponse<ArPdcDto>> getPdcs(
            @RequestParam Long companyId,
            @RequestParam(required = false) ArPdcStatus status,
            Pageable pageable) {
        return ApiResponse.success("PDCs retrieved",
                pdcService.getPdcs(companyId, status, pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new post-dated cheque")
    @PreAuthorize("hasAuthority('AR_PDC_CREATE')")
    public ApiResponse<ArPdcDto> createPdc(
            @RequestParam Long companyId,
            @Valid @RequestBody CreateArPdcRequest request) {
        return ApiResponse.success("PDC created", pdcService.createPdc(request, companyId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get PDC by ID")
    @PreAuthorize("hasAuthority('AR_PDC_VIEW')")
    public ApiResponse<ArPdcDto> getPdc(@PathVariable Long id) {
        return ApiResponse.success("PDC retrieved", pdcService.getPdc(id));
    }

    @PostMapping("/{id}/deposit")
    @Operation(summary = "Mark PDC as deposited (PENDING → DEPOSITED)")
    @PreAuthorize("hasAuthority('AR_PDC_UPDATE')")
    public ApiResponse<ArPdcDto> depositCheque(@PathVariable Long id) {
        return ApiResponse.success("PDC marked as deposited", pdcService.depositCheque(id));
    }

    @PostMapping("/{id}/clear")
    @Operation(summary = "Mark PDC as cleared and create receipt (DEPOSITED → CLEARED)")
    @PreAuthorize("hasAuthority('AR_PDC_UPDATE')")
    public ApiResponse<ArPdcDto> clearCheque(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        Long fiscalPeriodId = Long.valueOf(body.get("fiscalPeriodId").toString());
        return ApiResponse.success("PDC cleared and receipt created",
                pdcService.clearCheque(id, fiscalPeriodId));
    }

    @PostMapping("/{id}/bounce")
    @Operation(summary = "Mark PDC as bounced (DEPOSITED → BOUNCED)")
    @PreAuthorize("hasAuthority('AR_PDC_UPDATE')")
    public ApiResponse<ArPdcDto> bounceCheque(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        return ApiResponse.success("PDC marked as bounced", pdcService.bounceCheque(id));
    }

    @GetMapping("/maturing")
    @Operation(summary = "List PDCs maturing within a date range")
    @PreAuthorize("hasAuthority('AR_PDC_VIEW')")
    public ApiResponse<List<ArPdcDto>> getMaturingCheques(
            @RequestParam Long companyId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.success("Maturing PDCs retrieved",
                pdcService.getMaturingCheques(companyId, from, to));
    }
}
