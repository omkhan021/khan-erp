package com.khantrader.erp.gl.repository;

import com.khantrader.erp.gl.entity.GlAccountBalanceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GlAccountBalanceRepository extends JpaRepository<GlAccountBalanceEntity, Long> {

    List<GlAccountBalanceEntity> findByCompanyIdAndFiscalPeriodId(Long companyId, Long fiscalPeriodId);

    Optional<GlAccountBalanceEntity> findByCompanyIdAndFiscalPeriodIdAndAccountId(
            Long companyId, Long fiscalPeriodId, Long accountId);

    /** Fetch balances for all periods in a fiscal year (roll-forward use case). */
    @Query("""
            SELECT b FROM GlAccountBalanceEntity b
            WHERE b.companyId = :companyId
              AND b.fiscalPeriodId IN (
                  SELECT fp.id FROM com.khantrader.erp.core.entity.FiscalPeriodEntity fp
                  WHERE fp.fiscalYearId = :fiscalYearId
              )
            ORDER BY b.fiscalPeriodId, b.account.accountCode
            """)
    List<GlAccountBalanceEntity> findByCompanyIdAndFiscalYearId(
            @Param("companyId") Long companyId,
            @Param("fiscalYearId") Long fiscalYearId);

    /** All account balances for a company in a period ordered for trial balance output. */
    @Query("""
            SELECT b FROM GlAccountBalanceEntity b
            WHERE b.companyId = :companyId
              AND b.fiscalPeriodId = :fiscalPeriodId
            ORDER BY b.account.accountCode
            """)
    List<GlAccountBalanceEntity> findForTrialBalance(
            @Param("companyId") Long companyId,
            @Param("fiscalPeriodId") Long fiscalPeriodId);
}
