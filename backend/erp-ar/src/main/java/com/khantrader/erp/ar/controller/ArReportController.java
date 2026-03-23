package com.khantrader.erp.ar.controller;

import com.khantrader.erp.ar.dto.*;
import com.khantrader.erp.ar.service.ArReportService;
import com.khantrader.erp.core.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * REST controller exposing AR analytical and compliance reports.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ar/reports")
@Tag(name = "AR - Reports", description = "AR aging, statements, tax register and management reports")
public class ArReportController {

    private final ArReportService reportService;

    @GetMapping("/aging")
    @Operation(summary = "AR aging report grouped by customer")
    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public ApiResponse<List<ArAgingRow>> getAgingReport(
            @RequestParam Long companyId,
            @RequestParam(defaultValue = "json") String format) {
        return ApiResponse.success("AR aging report",
                reportService.getAgingReport(companyId));
    }

    @GetMapping("/customer-statement")
    @Operation(summary = "Customer account statement for a date range")
    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public ApiResponse<CustomerStatementDto> getCustomerStatement(
            @RequestParam Long customerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "json") String format) {
        return ApiResponse.success("Customer statement",
                reportService.getCustomerStatement(customerId, from, to));
    }

    @GetMapping("/output-tax-register")
    @Operation(summary = "Output tax register for a date range")
    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public ApiResponse<List<Map<String, Object>>> getOutputTaxRegister(
            @RequestParam Long companyId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "json") String format) {
        return ApiResponse.success("Output tax register",
                reportService.getOutputTaxRegister(companyId, from, to));
    }

    @GetMapping("/sales-register")
    @Operation(summary = "Sales register (posted invoices) for a date range")
    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public ApiResponse<List<Map<String, Object>>> getSalesRegister(
            @RequestParam Long companyId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "json") String format) {
        return ApiResponse.success("Sales register",
                reportService.getSalesRegister(companyId, from, to));
    }

    @GetMapping("/cash-projection")
    @Operation(summary = "Expected cash inflows from invoices and PDC cheques")
    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public ApiResponse<List<CashProjectionRow>> getCashProjection(
            @RequestParam Long companyId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "json") String format) {
        return ApiResponse.success("Cash projection",
                reportService.getCashProjection(companyId, from, to));
    }

    @GetMapping("/average-collection-period")
    @Operation(summary = "Days Sales Outstanding (DSO) for the company year-to-date")
    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public ApiResponse<Map<String, Object>> getAverageCollectionPeriod(
            @RequestParam Long companyId) {
        return ApiResponse.success("Average collection period",
                reportService.getAverageCollectionPeriod(companyId));
    }

    @GetMapping("/outstanding-invoices")
    @Operation(summary = "All outstanding (unpaid) invoices, optionally filtered by customer")
    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public ApiResponse<List<ArInvoiceSummaryDto>> getOutstandingInvoices(
            @RequestParam Long companyId,
            @RequestParam(required = false) Long customerId) {
        return ApiResponse.success("Outstanding invoices",
                reportService.getOutstandingInvoices(companyId, customerId));
    }
}
