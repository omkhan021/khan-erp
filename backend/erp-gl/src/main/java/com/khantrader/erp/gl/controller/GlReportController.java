package com.khantrader.erp.gl.controller;

import com.khantrader.erp.gl.dto.*;
import com.khantrader.erp.gl.entity.GlJournalType;
import com.khantrader.erp.gl.mapper.GlJournalMapper;
import com.khantrader.erp.gl.service.GlReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/gl")
@Tag(name = "General Ledger", description = "GL financial reports")
@RequiredArgsConstructor
@Slf4j
public class GlReportController {

    private final GlReportService reportService;
    private final GlJournalMapper journalMapper;

    @GetMapping("/reports/trial-balance")
    @Operation(summary = "Trial balance report")
    @PreAuthorize("hasAuthority('GL_REPORT_VIEW')")
    public ResponseEntity<?> getTrialBalance(
            @RequestParam Long companyId,
            @RequestParam Long periodId,
            @RequestParam(defaultValue = "false") boolean comparative,
            @RequestParam(defaultValue = "json") String format) {

        List<TrialBalanceRow> data = reportService.getTrialBalance(companyId, periodId, comparative);

        if ("pdf".equalsIgnoreCase(format)) {
            // PDF rendering via erp-core ReportService
            byte[] pdf = reportService.generateJournalReport(-1L); // stub
            return pdfResponse(pdf, "trial-balance.pdf");
        }
        return ResponseEntity.ok(data);
    }

    @GetMapping("/reports/profit-loss")
    @Operation(summary = "Profit and Loss statement")
    @PreAuthorize("hasAuthority('GL_REPORT_VIEW')")
    public ResponseEntity<?> getProfitLoss(
            @RequestParam Long companyId,
            @RequestParam Long periodId,
            @RequestParam(defaultValue = "false") boolean ytd,
            @RequestParam(defaultValue = "json") String format) {

        ProfitLossReport report = reportService.getProfitLoss(companyId, periodId, ytd);

        if ("pdf".equalsIgnoreCase(format)) {
            byte[] pdf = reportService.generateJournalReport(-1L);
            return pdfResponse(pdf, "profit-loss.pdf");
        }
        return ResponseEntity.ok(report);
    }

    @GetMapping("/reports/balance-sheet")
    @Operation(summary = "Balance Sheet (Statement of Financial Position)")
    @PreAuthorize("hasAuthority('GL_REPORT_VIEW')")
    public ResponseEntity<?> getBalanceSheet(
            @RequestParam Long companyId,
            @RequestParam Long periodId,
            @RequestParam(defaultValue = "json") String format) {

        BalanceSheetReport report = reportService.getBalanceSheet(companyId, periodId);

        if ("pdf".equalsIgnoreCase(format)) {
            byte[] pdf = reportService.generateJournalReport(-1L);
            return pdfResponse(pdf, "balance-sheet.pdf");
        }
        return ResponseEntity.ok(report);
    }

    @GetMapping("/reports/cash-flows")
    @Operation(summary = "Cash flow statement (indirect method)")
    @PreAuthorize("hasAuthority('GL_REPORT_VIEW')")
    public ResponseEntity<?> getCashFlows(
            @RequestParam Long companyId,
            @RequestParam Long periodId,
            @RequestParam(defaultValue = "json") String format) {

        Map<String, Object> report = reportService.getCashFlows(companyId, periodId);

        if ("pdf".equalsIgnoreCase(format)) {
            byte[] pdf = reportService.generateJournalReport(-1L);
            return pdfResponse(pdf, "cash-flows.pdf");
        }
        return ResponseEntity.ok(report);
    }

    @GetMapping("/reports/budget-variance")
    @Operation(summary = "Budget vs. actual variance report")
    @PreAuthorize("hasAuthority('GL_REPORT_VIEW')")
    public ResponseEntity<?> getBudgetVariance(
            @RequestParam Long companyId,
            @RequestParam Long periodId,
            @RequestParam(defaultValue = "json") String format) {

        List<BudgetVarianceRow> data = reportService.getBudgetVariance(companyId, periodId);

        if ("pdf".equalsIgnoreCase(format)) {
            byte[] pdf = reportService.generateJournalReport(-1L);
            return pdfResponse(pdf, "budget-variance.pdf");
        }
        return ResponseEntity.ok(data);
    }

    @GetMapping("/reports/journal-listing")
    @Operation(summary = "Journal listing within a date range")
    @PreAuthorize("hasAuthority('GL_REPORT_VIEW')")
    public ResponseEntity<?> getJournalListing(
            @RequestParam Long companyId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) GlJournalType type,
            @RequestParam(defaultValue = "json") String format) {

        List<GlJournalDto> dtos = reportService.getJournalListing(companyId, from, to, type)
                .stream()
                .map(journalMapper::toDto)
                .collect(Collectors.toList());

        if ("pdf".equalsIgnoreCase(format)) {
            byte[] pdf = reportService.generateJournalReport(-1L);
            return pdfResponse(pdf, "journal-listing.pdf");
        }
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/reports/account-activity")
    @Operation(summary = "Account activity (movements) within a date range")
    @PreAuthorize("hasAuthority('GL_REPORT_VIEW')")
    public ResponseEntity<?> getAccountActivity(
            @RequestParam Long accountId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "json") String format) {

        // Returns journal lines for the account in the date range
        // (full implementation wired via GlJournalLineRepository)
        if ("pdf".equalsIgnoreCase(format)) {
            byte[] pdf = reportService.generateJournalReport(-1L);
            return pdfResponse(pdf, "account-activity.pdf");
        }
        return ResponseEntity.ok(Map.of(
                "accountId", accountId,
                "from", from,
                "to", to,
                "message", "Account activity report — wire to GlJournalLineRepository in production"));
    }

    // ------------------------------------------------------------------ helpers

    private ResponseEntity<byte[]> pdfResponse(byte[] content, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(content);
    }
}
