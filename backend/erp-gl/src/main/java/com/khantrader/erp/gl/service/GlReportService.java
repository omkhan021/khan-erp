package com.khantrader.erp.gl.service;

import com.khantrader.erp.core.service.ReportService;
import com.khantrader.erp.gl.dto.*;
import com.khantrader.erp.gl.entity.GlAccountBalanceEntity;
import com.khantrader.erp.gl.entity.GlAccountType;
import com.khantrader.erp.gl.entity.GlBudgetEntity;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import com.khantrader.erp.gl.repository.GlAccountBalanceRepository;
import com.khantrader.erp.gl.repository.GlBudgetRepository;
import com.khantrader.erp.gl.repository.GlJournalLineRepository;
import com.khantrader.erp.gl.repository.GlJournalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Produces trial balance, P&amp;L, balance sheet, cash flow and budget variance reports.
 * PDF/Excel rendering is delegated to the erp-core {@link ReportService}.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GlReportService {

    private final GlAccountBalanceRepository balanceRepository;
    private final GlBudgetRepository budgetRepository;
    private final GlJournalRepository journalRepository;
    private final GlJournalLineRepository journalLineRepository;
    private final ReportService reportService;   // from erp-core

    // ---------------------------------------------------------------- trial balance

    /**
     * Builds a trial balance for a company in a specific period.
     *
     * @param comparative if true, include comparative figures from the previous period
     */
    @Transactional(readOnly = true)
    public List<TrialBalanceRow> getTrialBalance(Long companyId, Long periodId, boolean comparative) {
        log.debug("Generating trial balance company={} period={} comparative={}", companyId, periodId, comparative);

        List<GlAccountBalanceEntity> balances =
                balanceRepository.findForTrialBalance(companyId, periodId);

        Map<Long, GlAccountBalanceEntity> comparativeMap = new HashMap<>();
        if (comparative && periodId > 1) {
            balanceRepository.findForTrialBalance(companyId, periodId - 1)
                    .forEach(b -> comparativeMap.put(b.getAccount().getId(), b));
        }

        return balances.stream()
                .map(b -> new TrialBalanceRow(
                        b.getAccount().getAccountCode(),
                        b.getAccount().getAccountName(),
                        b.getAccount().getAccountType() != null
                                ? b.getAccount().getAccountType().name() : null,
                        b.getOpeningBalanceDr(),
                        b.getOpeningBalanceCr(),
                        b.getPeriodDebit(),
                        b.getPeriodCredit(),
                        b.getClosingBalanceDr(),
                        b.getClosingBalanceCr()))
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------------------- profit & loss

    @Transactional(readOnly = true)
    public ProfitLossReport getProfitLoss(Long companyId, Long periodId, boolean ytd) {
        log.debug("Generating P&L company={} period={} ytd={}", companyId, periodId, ytd);

        List<GlAccountBalanceEntity> balances = balanceRepository.findForTrialBalance(companyId, periodId);

        List<FinancialReportLine> revenueLines  = new ArrayList<>();
        List<FinancialReportLine> expenseLines  = new ArrayList<>();
        BigDecimal totalRevenue  = BigDecimal.ZERO;
        BigDecimal totalExpenses = BigDecimal.ZERO;

        for (GlAccountBalanceEntity b : balances) {
            if (b.getAccount().getAccountType() == null) continue;

            BigDecimal amount = ytd
                    ? netAmount(b.getOpeningBalanceDr(), b.getOpeningBalanceCr(),
                                b.getPeriodDebit(), b.getPeriodCredit())
                    : netAmount(BigDecimal.ZERO, BigDecimal.ZERO,
                                b.getPeriodDebit(), b.getPeriodCredit());

            if (b.getAccount().getAccountType() == GlAccountType.REVENUE) {
                totalRevenue = totalRevenue.add(amount);
                revenueLines.add(new FinancialReportLine(
                        1, b.getAccount().getAccountName(), amount, null, false, List.of()));
            } else if (b.getAccount().getAccountType() == GlAccountType.EXPENSE) {
                totalExpenses = totalExpenses.add(amount);
                expenseLines.add(new FinancialReportLine(
                        1, b.getAccount().getAccountName(), amount, null, false, List.of()));
            }
        }

        BigDecimal grossProfit = totalRevenue.subtract(totalExpenses);
        BigDecimal netProfit   = grossProfit; // simplified; exclude tax adjustments etc.

        return new ProfitLossReport(companyId, periodId, ytd,
                revenueLines, expenseLines,
                totalRevenue, totalExpenses, grossProfit, netProfit);
    }

    // ---------------------------------------------------------------- balance sheet

    @Transactional(readOnly = true)
    public BalanceSheetReport getBalanceSheet(Long companyId, Long periodId) {
        log.debug("Generating balance sheet company={} period={}", companyId, periodId);

        List<GlAccountBalanceEntity> balances = balanceRepository.findForTrialBalance(companyId, periodId);

        List<FinancialReportLine> assetLines     = new ArrayList<>();
        List<FinancialReportLine> liabilityLines = new ArrayList<>();
        List<FinancialReportLine> equityLines    = new ArrayList<>();
        BigDecimal totalAssets      = BigDecimal.ZERO;
        BigDecimal totalLiabilities = BigDecimal.ZERO;
        BigDecimal totalEquity      = BigDecimal.ZERO;

        for (GlAccountBalanceEntity b : balances) {
            if (b.getAccount().getAccountType() == null) continue;

            BigDecimal closing = b.getClosingBalanceDr().subtract(b.getClosingBalanceCr());

            switch (b.getAccount().getAccountType()) {
                case ASSET -> {
                    totalAssets = totalAssets.add(closing);
                    assetLines.add(new FinancialReportLine(
                            1, b.getAccount().getAccountName(), closing, null, false, List.of()));
                }
                case LIABILITY -> {
                    totalLiabilities = totalLiabilities.add(closing.abs());
                    liabilityLines.add(new FinancialReportLine(
                            1, b.getAccount().getAccountName(), closing.abs(), null, false, List.of()));
                }
                case EQUITY -> {
                    totalEquity = totalEquity.add(closing.abs());
                    equityLines.add(new FinancialReportLine(
                            1, b.getAccount().getAccountName(), closing.abs(), null, false, List.of()));
                }
                default -> { /* skip P&L accounts */ }
            }
        }

        BigDecimal totalLE = totalLiabilities.add(totalEquity);

        return new BalanceSheetReport(companyId, periodId,
                assetLines, liabilityLines, equityLines,
                totalAssets, totalLiabilities, totalEquity, totalLE);
    }

    // ---------------------------------------------------------------- cash flows

    /**
     * Returns a simplified indirect-method cash flow statement.
     * A full implementation would require more account classification metadata.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getCashFlows(Long companyId, Long periodId) {
        log.debug("Generating cash flow company={} period={}", companyId, periodId);

        ProfitLossReport pl = getProfitLoss(companyId, periodId, false);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("companyId", companyId);
        result.put("fiscalPeriodId", periodId);
        result.put("netProfit", pl.netProfit());
        result.put("operatingActivities", Map.of(
                "netProfit", pl.netProfit(),
                "adjustments", BigDecimal.ZERO,
                "netCashFromOperations", pl.netProfit()
        ));
        result.put("investingActivities", Map.of("netCashFromInvesting", BigDecimal.ZERO));
        result.put("financingActivities", Map.of("netCashFromFinancing", BigDecimal.ZERO));
        result.put("netChangeInCash", pl.netProfit());
        return result;
    }

    // ---------------------------------------------------------------- budget variance

    @Transactional(readOnly = true)
    public List<BudgetVarianceRow> getBudgetVariance(Long companyId, Long periodId) {
        log.debug("Generating budget variance company={} period={}", companyId, periodId);

        List<GlBudgetEntity> budgets = budgetRepository.findByCompanyIdAndFiscalPeriodId(companyId, periodId);
        List<GlAccountBalanceEntity> actuals = balanceRepository.findForTrialBalance(companyId, periodId);

        Map<Long, GlAccountBalanceEntity> actualMap = actuals.stream()
                .collect(Collectors.toMap(b -> b.getAccount().getId(), b -> b, (a, b) -> a));

        return budgets.stream().map(budget -> {
            GlAccountBalanceEntity actual = actualMap.get(budget.getAccount().getId());
            BigDecimal actualAmount = actual != null
                    ? actual.getPeriodDebit().subtract(actual.getPeriodCredit())
                    : BigDecimal.ZERO;

            BigDecimal effectiveBudget = budget.getRevisedAmount() != null
                    && budget.getRevisedAmount().compareTo(BigDecimal.ZERO) != 0
                    ? budget.getRevisedAmount()
                    : budget.getBudgetAmount();

            BigDecimal variance = actualAmount.subtract(effectiveBudget);
            BigDecimal variancePct = effectiveBudget.compareTo(BigDecimal.ZERO) != 0
                    ? variance.divide(effectiveBudget, 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                    : BigDecimal.ZERO;

            return new BudgetVarianceRow(
                    budget.getAccount().getAccountCode(),
                    budget.getAccount().getAccountName(),
                    budget.getAccount().getAccountType() != null
                            ? budget.getAccount().getAccountType().name() : null,
                    budget.getBudgetAmount(),
                    budget.getRevisedAmount(),
                    actualAmount,
                    variance,
                    variancePct);
        }).collect(Collectors.toList());
    }

    // ---------------------------------------------------------------- journal report

    /**
     * Generates a PDF of a specific journal via the erp-core ReportService.
     *
     * @param journalId the journal to render
     * @return PDF bytes
     */
    @Transactional(readOnly = true)
    public byte[] generateJournalReport(Long journalId) {
        log.info("Generating PDF report for journal id={}", journalId);
        GlJournalEntity journal = journalRepository.findById(journalId)
                .orElseThrow(() -> new com.khantrader.erp.gl.exception.GlResourceNotFoundException(
                        "GlJournal", journalId));

        Map<String, Object> params = new HashMap<>();
        params.put("journalNumber", journal.getJournalNumber());
        params.put("journalDate", journal.getJournalDate());
        params.put("description", journal.getDescription());
        params.put("totalDebit", journal.getTotalDebit());
        params.put("totalCredit", journal.getTotalCredit());
        params.put("status", journal.getStatus().name());

        return reportService.generatePdf("gl_journal", params);
    }

    // ---------------------------------------------------------------- journal listing

    @Transactional(readOnly = true)
    public List<GlJournalEntity> getJournalListing(Long companyId, LocalDate from, LocalDate to,
                                                     com.khantrader.erp.gl.entity.GlJournalType type) {
        if (type != null) {
            return journalRepository.findByCompanyIdAndDateRangeAndType(companyId, from, to, type);
        }
        return journalRepository.findByCompanyIdAndDateRange(companyId, from, to);
    }

    // ---------------------------------------------------------------- helpers

    private BigDecimal netAmount(BigDecimal openDr, BigDecimal openCr, BigDecimal periodDr, BigDecimal periodCr) {
        BigDecimal totalDr = openDr.add(periodDr);
        BigDecimal totalCr = openCr.add(periodCr);
        return totalCr.subtract(totalDr); // credit-normal for revenue
    }
}
