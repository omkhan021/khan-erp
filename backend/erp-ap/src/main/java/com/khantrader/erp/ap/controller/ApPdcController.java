package com.khantrader.erp.ap.controller;

import com.khantrader.erp.ap.dto.ApPdcDto;
import com.khantrader.erp.ap.dto.CreateApPdcRequest;
import com.khantrader.erp.ap.entity.ApPdcStatus;
import com.khantrader.erp.ap.service.ApPdcService;
import com.khantrader.erp.core.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for AP Post-Dated Cheque (PDC) management.
 *
 * <p>Supports issuing PDCs, presenting them to the bank, clearing them
 * (which auto-creates a payment), and recording bounces.</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/ap/pdc")
@RequiredArgsConstructor
@Tag(name = "AP - PDC", description = "Post-Dated Cheque management for Accounts Payable")
public class ApPdcController {

    private final ApPdcService pdcService;

    @GetMapping
    @Operation(summary = "List PDCs with optional status filter")
    public ResponseEntity<ApiResponse<List<ApPdcDto>>> getPdcs(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Optional PDC status filter")
            @RequestParam(required = false) ApPdcStatus status) {

        return ResponseEntity.ok(ApiResponse.success("PDCs retrieved",
                pdcService.getPdcs(companyId, status)));
    }

    @GetMapping("/maturing")
    @Operation(summary = "List PENDING PDCs with cheque dates in the given date range")
    public ResponseEntity<ApiResponse<List<ApPdcDto>>> getMaturingCheques(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Start of maturity date range (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "End of maturity date range (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        return ResponseEntity.ok(ApiResponse.success("Maturing cheques retrieved",
                pdcService.getMaturingCheques(companyId, from, to)));
    }

    @PostMapping
    @Operation(summary = "Issue a new Post-Dated Cheque in PENDING status")
    public ResponseEntity<ApiResponse<ApPdcDto>> createPdc(
            @Valid @RequestBody CreateApPdcRequest req,
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId) {

        ApPdcDto dto = pdcService.createPdc(req, companyId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("PDC created", dto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a PDC by ID")
    public ResponseEntity<ApiResponse<ApPdcDto>> getPdc(
            @Parameter(description = "PDC ID", required = true)
            @PathVariable Long id) {

        return ResponseEntity.ok(ApiResponse.success("PDC retrieved", pdcService.getPdc(id)));
    }

    @PostMapping("/{id}/present")
    @Operation(summary = "Present a PENDING cheque to the bank (PENDING → PRESENTED)")
    public ResponseEntity<ApiResponse<ApPdcDto>> presentCheque(
            @Parameter(description = "PDC ID", required = true)
            @PathVariable Long id) {

        ApPdcDto dto = pdcService.presentCheque(id);
        return ResponseEntity.ok(ApiResponse.success("Cheque presented", dto));
    }

    @PostMapping("/{id}/clear")
    @Operation(summary = "Clear a PRESENTED cheque (PRESENTED → CLEARED) and create a payment")
    public ResponseEntity<ApiResponse<ApPdcDto>> clearCheque(
            @Parameter(description = "PDC ID", required = true)
            @PathVariable Long id) {

        ApPdcDto dto = pdcService.clearCheque(id);
        return ResponseEntity.ok(ApiResponse.success("Cheque cleared and payment created", dto));
    }

    @PostMapping("/{id}/bounce")
    @Operation(summary = "Mark a PRESENTED cheque as bounced (PRESENTED → BOUNCED)")
    public ResponseEntity<ApiResponse<ApPdcDto>> bounceCheque(
            @Parameter(description = "PDC ID", required = true)
            @PathVariable Long id,
            @RequestBody BounceRequest body) {

        ApPdcDto dto = pdcService.bounceCheque(id, body.reason());
        return ResponseEntity.ok(ApiResponse.success("Cheque marked as bounced", dto));
    }

    /**
     * Request body for the bounce endpoint.
     */
    public record BounceRequest(
            @NotBlank(message = "Bounce reason is required") String reason
    ) {}
}
