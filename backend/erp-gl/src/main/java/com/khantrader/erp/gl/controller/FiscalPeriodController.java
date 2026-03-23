package com.khantrader.erp.gl.controller;

import com.khantrader.erp.core.entity.FiscalPeriodEntity;
import com.khantrader.erp.gl.service.FiscalPeriodService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/gl")
@Tag(name = "General Ledger", description = "Fiscal period management")
@RequiredArgsConstructor
@Slf4j
public class FiscalPeriodController {

    private final FiscalPeriodService fiscalPeriodService;

    @GetMapping("/fiscal-periods")
    @Operation(summary = "List fiscal periods for a company and year")
    @PreAuthorize("hasAuthority('GL_PERIOD_VIEW')")
    public ResponseEntity<List<FiscalPeriodEntity>> getFiscalPeriods(
            @RequestParam Long companyId,
            @RequestParam Long yearId) {
        return ResponseEntity.ok(fiscalPeriodService.getByCompanyAndYear(companyId, yearId));
    }

    @PostMapping("/fiscal-periods/{id}/open")
    @Operation(summary = "Open a fiscal period for posting")
    @PreAuthorize("hasAuthority('GL_PERIOD_MANAGE')")
    public ResponseEntity<FiscalPeriodEntity> openPeriod(@PathVariable Long id) {
        return ResponseEntity.ok(fiscalPeriodService.openPeriod(id));
    }

    @PostMapping("/fiscal-periods/{id}/close")
    @Operation(summary = "Close a fiscal period — validates no unposted journals remain")
    @PreAuthorize("hasAuthority('GL_PERIOD_MANAGE')")
    public ResponseEntity<FiscalPeriodEntity> closePeriod(@PathVariable Long id) {
        return ResponseEntity.ok(fiscalPeriodService.closePeriod(id));
    }
}
