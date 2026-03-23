package com.khantrader.erp.gl.controller;

import com.khantrader.erp.gl.dto.BudgetUploadRequest;
import com.khantrader.erp.gl.dto.BudgetVarianceRow;
import com.khantrader.erp.gl.dto.GlBudgetDto;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import com.khantrader.erp.gl.entity.GlBudgetEntity;
import com.khantrader.erp.gl.exception.GlResourceNotFoundException;
import com.khantrader.erp.gl.repository.GlAccountRepository;
import com.khantrader.erp.gl.repository.GlBudgetRepository;
import com.khantrader.erp.gl.service.GlReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/gl")
@Tag(name = "General Ledger", description = "GL budget management")
@RequiredArgsConstructor
@Slf4j
public class GlBudgetController {

    private final GlBudgetRepository budgetRepository;
    private final GlAccountRepository accountRepository;
    private final GlReportService reportService;

    @GetMapping("/budgets")
    @Operation(summary = "List budgets for a fiscal year")
    @PreAuthorize("hasAuthority('GL_BUDGET_VIEW')")
    public ResponseEntity<List<GlBudgetDto>> getBudgets(
            @RequestParam Long companyId,
            @RequestParam Long fiscalYearId) {
        List<GlBudgetDto> dtos = budgetRepository.findByCompanyIdAndFiscalYearId(companyId, fiscalYearId)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @PostMapping("/budgets")
    @Operation(summary = "Create a single budget entry")
    @PreAuthorize("hasAuthority('GL_BUDGET_CREATE')")
    public ResponseEntity<GlBudgetDto> createBudget(
            @RequestParam Long companyId,
            @Valid @RequestBody BudgetUploadRequest request) {
        GlBudgetEntity saved = saveBudgetEntry(companyId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(saved));
    }

    @PostMapping("/budgets/upload")
    @Operation(summary = "Bulk upload budget entries (JSON array)")
    @PreAuthorize("hasAuthority('GL_BUDGET_CREATE')")
    public ResponseEntity<List<GlBudgetDto>> uploadBudgets(
            @RequestParam Long companyId,
            @Valid @RequestBody List<BudgetUploadRequest> requests) {
        List<GlBudgetDto> saved = requests.stream()
                .map(r -> toDto(saveBudgetEntry(companyId, r)))
                .collect(Collectors.toList());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/budgets/variance")
    @Operation(summary = "Budget vs. actual variance for a period")
    @PreAuthorize("hasAuthority('GL_BUDGET_VIEW')")
    public ResponseEntity<List<BudgetVarianceRow>> getBudgetVariance(
            @RequestParam Long companyId,
            @RequestParam Long periodId) {
        return ResponseEntity.ok(reportService.getBudgetVariance(companyId, periodId));
    }

    // ------------------------------------------------------------------ helpers

    private GlBudgetEntity saveBudgetEntry(Long companyId, BudgetUploadRequest request) {
        GlAccountEntity account = accountRepository.findById(request.accountId())
                .orElseThrow(() -> new GlResourceNotFoundException("GlAccount", request.accountId()));

        // Upsert: update if exists, create otherwise
        GlBudgetEntity budget = budgetRepository
                .findByCompanyIdAndFiscalPeriodIdAndAccountId(companyId,
                        request.fiscalPeriodId(), request.accountId())
                .orElseGet(() -> GlBudgetEntity.builder()
                        .companyId(companyId)
                        .fiscalYearId(request.fiscalYearId())
                        .fiscalPeriodId(request.fiscalPeriodId())
                        .account(account)
                        .build());

        budget.setBudgetAmount(request.budgetAmount());
        budget.setRevisedAmount(request.revisedAmount() != null
                ? request.revisedAmount() : BigDecimal.ZERO);
        budget.setBudgetType(request.budgetType() != null ? request.budgetType() : "ANNUAL");
        budget.setNotes(request.notes());

        return budgetRepository.save(budget);
    }

    private GlBudgetDto toDto(GlBudgetEntity e) {
        return new GlBudgetDto(
                e.getId(),
                e.getCompanyId(),
                e.getFiscalYearId(),
                e.getFiscalPeriodId(),
                e.getAccount().getId(),
                e.getAccount().getAccountCode(),
                e.getAccount().getAccountName(),
                e.getBudgetAmount(),
                e.getRevisedAmount(),
                e.getBudgetType(),
                e.getNotes(),
                e.getCreatedAt(),
                e.getUpdatedAt());
    }
}
