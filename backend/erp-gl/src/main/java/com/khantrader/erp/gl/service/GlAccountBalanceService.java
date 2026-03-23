package com.khantrader.erp.gl.service;

import com.khantrader.erp.core.entity.FiscalPeriodEntity;
import com.khantrader.erp.core.repository.FiscalPeriodRepository;
import com.khantrader.erp.gl.entity.GlAccountBalanceEntity;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import com.khantrader.erp.gl.entity.GlJournalLineEntity;
import com.khantrader.erp.gl.exception.GlResourceNotFoundException;
import com.khantrader.erp.gl.repository.GlAccountBalanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Maintains the materialised {@link GlAccountBalanceEntity} table.
 * Called after every journal is posted or reversed.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GlAccountBalanceService {

    private final GlAccountBalanceRepository balanceRepository;
    private final FiscalPeriodRepository fiscalPeriodRepository;

    // ------------------------------------------------------------------- writes

    /**
     * Applies all lines of a posted journal to the GL_ACCOUNT_BALANCES table.
     * Creates a balance record for a period/account combination on first encounter.
     *
     * @param journal a POSTED journal
     */
    @Transactional
    public void updateBalances(GlJournalEntity journal) {
        log.info("Updating account balances for journal {}", journal.getJournalNumber());

        for (GlJournalLineEntity line : journal.getLines()) {
            GlAccountBalanceEntity balance = findOrCreateBalance(
                    journal.getCompanyId(),
                    journal.getFiscalPeriodId(),
                    line.getAccount().getId());

            balance.setPeriodDebit(balance.getPeriodDebit().add(line.getBaseDebitAmount()));
            balance.setPeriodCredit(balance.getPeriodCredit().add(line.getBaseCreditAmount()));
            recalculateClosingBalance(balance);
            balanceRepository.save(balance);
        }
    }

    /**
     * Reverses balance changes from a previously posted journal (used when reversing).
     *
     * @param journal the original POSTED journal whose amounts are to be un-applied
     */
    @Transactional
    public void reverseBalances(GlJournalEntity journal) {
        log.info("Reversing account balance updates for journal {}", journal.getJournalNumber());

        for (GlJournalLineEntity line : journal.getLines()) {
            Optional<GlAccountBalanceEntity> balanceOpt = balanceRepository
                    .findByCompanyIdAndFiscalPeriodIdAndAccountId(
                            journal.getCompanyId(),
                            journal.getFiscalPeriodId(),
                            line.getAccount().getId());

            balanceOpt.ifPresent(balance -> {
                balance.setPeriodDebit(balance.getPeriodDebit().subtract(line.getBaseDebitAmount()));
                balance.setPeriodCredit(balance.getPeriodCredit().subtract(line.getBaseCreditAmount()));
                recalculateClosingBalance(balance);
                balanceRepository.save(balance);
            });
        }
    }

    // ------------------------------------------------------------------- reads

    /**
     * Returns the balance snapshot for a specific account and period.
     *
     * @throws GlResourceNotFoundException if no balance record exists
     */
    @Transactional(readOnly = true)
    public GlAccountBalanceEntity getAccountBalance(Long accountId, Long periodId) {
        return balanceRepository.findByCompanyIdAndFiscalPeriodIdAndAccountId(null, periodId, accountId)
                .orElseThrow(() -> new GlResourceNotFoundException(
                        "No balance record found for accountId=" + accountId
                                + " and periodId=" + periodId));
    }

    /**
     * Finds or creates a balance record, seeding opening balance from the previous period.
     */
    @Transactional(readOnly = true)
    public GlAccountBalanceEntity getAccountBalanceForCompany(Long companyId, Long accountId, Long periodId) {
        return balanceRepository
                .findByCompanyIdAndFiscalPeriodIdAndAccountId(companyId, periodId, accountId)
                .orElse(GlAccountBalanceEntity.builder()
                        .companyId(companyId)
                        .fiscalPeriodId(periodId)
                        .build());
    }

    /**
     * Roll-forward balances from the last period of a fiscal year to the first
     * period of the next year.  This transfers closing balances into opening
     * balances of the new year's first period for balance-sheet accounts.
     *
     * @param fiscalYearId the fiscal year whose last period provides the closing balances
     */
    @Transactional
    public void rollForwardBalances(Long fiscalYearId) {
        log.info("Rolling forward balances for fiscal year {}", fiscalYearId);

        List<FiscalPeriodEntity> periods = fiscalPeriodRepository
                .findByFiscalYearIdOrderByPeriodNumber(fiscalYearId);

        if (periods.isEmpty()) {
            log.warn("No periods found for fiscal year {}", fiscalYearId);
            return;
        }

        FiscalPeriodEntity lastPeriod = periods.get(periods.size() - 1);
        List<GlAccountBalanceEntity> lastPeriodBalances = balanceRepository
                .findByCompanyIdAndFiscalPeriodId(lastPeriod.getCompanyId(), lastPeriod.getId());

        // Locate the first period of the next year
        List<FiscalPeriodEntity> nextYearPeriods = fiscalPeriodRepository
                .findByFiscalYearIdOrderByPeriodNumber(fiscalYearId + 1);

        if (nextYearPeriods.isEmpty()) {
            log.warn("No periods found for fiscal year {} (next year), skipping roll-forward.", fiscalYearId + 1);
            return;
        }

        FiscalPeriodEntity firstNextPeriod = nextYearPeriods.get(0);

        for (GlAccountBalanceEntity src : lastPeriodBalances) {
            // Only roll-forward balance-sheet accounts (ASSET, LIABILITY, EQUITY)
            String accountType = src.getAccount().getAccountType() != null
                    ? src.getAccount().getAccountType().name() : "";

            if (!accountType.equals("ASSET") && !accountType.equals("LIABILITY")
                    && !accountType.equals("EQUITY")) {
                continue;
            }

            GlAccountBalanceEntity next = findOrCreateBalance(
                    src.getCompanyId(), firstNextPeriod.getId(), src.getAccount().getId());

            next.setOpeningBalanceDr(src.getClosingBalanceDr());
            next.setOpeningBalanceCr(src.getClosingBalanceCr());
            recalculateClosingBalance(next);
            balanceRepository.save(next);
        }

        log.info("Roll-forward complete for fiscal year {}. {} balance(s) carried forward.",
                fiscalYearId, lastPeriodBalances.size());
    }

    // ------------------------------------------------------------------ private

    private GlAccountBalanceEntity findOrCreateBalance(Long companyId, Long periodId, Long accountId) {
        return balanceRepository
                .findByCompanyIdAndFiscalPeriodIdAndAccountId(companyId, periodId, accountId)
                .orElseGet(() -> balanceRepository.save(
                        GlAccountBalanceEntity.builder()
                                .companyId(companyId)
                                .fiscalPeriodId(periodId)
                                .openingBalanceDr(BigDecimal.ZERO)
                                .openingBalanceCr(BigDecimal.ZERO)
                                .periodDebit(BigDecimal.ZERO)
                                .periodCredit(BigDecimal.ZERO)
                                .closingBalanceDr(BigDecimal.ZERO)
                                .closingBalanceCr(BigDecimal.ZERO)
                                .build()));
    }

    /**
     * Closing balance = opening + period movements.
     * Debit-normal: closingDr = openingDr + periodDr - periodCr (floor 0).
     * Credit-normal handled symmetrically.
     */
    private void recalculateClosingBalance(GlAccountBalanceEntity balance) {
        BigDecimal netDr = balance.getOpeningBalanceDr()
                .add(balance.getPeriodDebit())
                .subtract(balance.getPeriodCredit());
        BigDecimal netCr = balance.getOpeningBalanceCr()
                .add(balance.getPeriodCredit())
                .subtract(balance.getPeriodDebit());

        if (netDr.compareTo(BigDecimal.ZERO) >= 0) {
            balance.setClosingBalanceDr(netDr);
            balance.setClosingBalanceCr(BigDecimal.ZERO);
        } else {
            balance.setClosingBalanceDr(BigDecimal.ZERO);
            balance.setClosingBalanceCr(netCr);
        }
    }
}
