package com.khantrader.erp.ap.controller;

import com.khantrader.erp.ap.dto.ApAgingRow;
import com.khantrader.erp.ap.dto.ApInvoiceDto;
import com.khantrader.erp.ap.dto.ApInvoiceSummaryDto;
import com.khantrader.erp.ap.dto.ApPaymentDto;
import com.khantrader.erp.ap.dto.SupplierDto;
import com.khantrader.erp.ap.service.ApReportService;
import com.khantrader.erp.core.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for Accounts Payable reports.
 *
 * <p>All report endpoints support a {@code format} parameter:
 * <ul>
 *   <li>{@code json} (default) — returns data wrapped in {@link ApiResponse}</li>
 *   <li>{@code pdf} — returns a PDF byte stream (placeholder implementation)</li>
 *   <li>{@code excel} — returns an Excel byte stream (placeholder implementation)</li>
 * </ul>
 * PDF and Excel rendering would be integrated with a reporting library (e.g., JasperReports,
 * Apache POI) in a full production implementation.</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/ap/reports")
@RequiredArgsConstructor
@Tag(name = "AP - Reports", description = "Accounts Payable financial reports")
public class ApReportController {

    private final ApReportService reportService;

    @GetMapping("/aging")
    @Operation(summary = "AP aging report grouped by supplier and due-date buckets")
    public ResponseEntity<?> getAging(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Response format: json | pdf | excel")
            @RequestParam(defaultValue = "json") String format) {

        List<ApAgingRow> data = reportService.getAgingReport(companyId);
        return buildResponse(format, "AP_Aging", data,
                ApiResponse.success("Aging report generated", data));
    }

    @GetMapping("/purchase-register")
    @Operation(summary = "Purchase register — all posted invoices in the date range")
    public ResponseEntity<?> getPurchaseRegister(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Start date (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "End date (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Response format: json | pdf | excel")
            @RequestParam(defaultValue = "json") String format) {

        List<ApInvoiceSummaryDto> data = reportService.getPurchaseRegister(companyId, from, to);
        return buildResponse(format, "Purchase_Register", data,
                ApiResponse.success("Purchase register generated", data));
    }

    @GetMapping("/input-tax-register")
    @Operation(summary = "Input tax register — posted invoices with tax amounts in the date range")
    public ResponseEntity<?> getInputTaxRegister(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Start date (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "End date (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Response format: json | pdf | excel")
            @RequestParam(defaultValue = "json") String format) {

        List<ApInvoiceDto> data = reportService.getInputTaxRegister(companyId, from, to);
        return buildResponse(format, "Input_Tax_Register", data,
                ApiResponse.success("Input tax register generated", data));
    }

    @GetMapping("/payment-report")
    @Operation(summary = "Payment report — all posted payments in the date range")
    public ResponseEntity<?> getPaymentReport(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Start date (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "End date (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Response format: json | pdf | excel")
            @RequestParam(defaultValue = "json") String format) {

        List<ApPaymentDto> data = reportService.getPaymentReport(companyId, from, to);
        return buildResponse(format, "Payment_Report", data,
                ApiResponse.success("Payment report generated", data));
    }

    @GetMapping("/supplier-balance-list")
    @Operation(summary = "Supplier balance list — all active suppliers with outstanding balances")
    public ResponseEntity<?> getSupplierBalanceList(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Response format: json | pdf | excel")
            @RequestParam(defaultValue = "json") String format) {

        List<SupplierDto> data = reportService.getSupplierBalanceList(companyId);
        return buildResponse(format, "Supplier_Balance_List", data,
                ApiResponse.success("Supplier balance list generated", data));
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    /**
     * Builds the appropriate response based on the requested format.
     *
     * <p>For {@code json}: wraps the data in an {@link ApiResponse} and returns 200 OK.<br>
     * For {@code pdf} / {@code excel}: returns a {@code byte[]} placeholder with the
     * appropriate Content-Type and Content-Disposition headers. A full implementation
     * would render the report using a library such as JasperReports or Apache POI.</p>
     *
     * @param format       the requested format string
     * @param reportName   base name used in the download filename
     * @param data         the report data (used for byte conversion in future)
     * @param jsonResponse the pre-built JSON response to return for format=json
     * @return the appropriate ResponseEntity
     */
    @SuppressWarnings("unchecked")
    private ResponseEntity<?> buildResponse(String format, String reportName,
                                             Object data, ApiResponse<?> jsonResponse) {
        switch (format.toLowerCase()) {
            case "pdf" -> {
                // Placeholder: in production, render via JasperReports / iText
                byte[] pdfBytes = generatePlaceholderBytes("PDF export for " + reportName);
                return ResponseEntity.status(HttpStatus.OK)
                        .header(HttpHeaders.CONTENT_DISPOSITION,
                                "attachment; filename=\"" + reportName + ".pdf\"")
                        .contentType(MediaType.APPLICATION_PDF)
                        .body(pdfBytes);
            }
            case "excel" -> {
                // Placeholder: in production, render via Apache POI
                byte[] excelBytes = generatePlaceholderBytes("Excel export for " + reportName);
                return ResponseEntity.status(HttpStatus.OK)
                        .header(HttpHeaders.CONTENT_DISPOSITION,
                                "attachment; filename=\"" + reportName + ".xlsx\"")
                        .contentType(MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                        .body(excelBytes);
            }
            default -> {
                return ResponseEntity.ok(jsonResponse);
            }
        }
    }

    /**
     * Generates a placeholder byte array representing a not-yet-implemented binary export.
     *
     * <p>Replace this with actual JasperReports or Apache POI rendering in production.</p>
     */
    private byte[] generatePlaceholderBytes(String message) {
        return message.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }
}
