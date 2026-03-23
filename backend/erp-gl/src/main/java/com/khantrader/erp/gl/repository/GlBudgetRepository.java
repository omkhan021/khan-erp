package com.khantrader.erp.gl.repository;

import com.khantrader.erp.gl.entity.GlAccountEntity;
import com.khantrader.erp.gl.entity.GlBudgetEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GlBudgetRepository extends JpaRepository<GlBudgetEntity, Long> {

    Optional<GlBudgetEntity> findByCompanyIdAndFiscalPeriodIdAndAccount(
            Long companyId, Long fiscalPeriodId, GlAccountEntity account);

    Optional<GlBudgetEntity> findByCompanyIdAndFiscalPeriodIdAndAccountId(
            Long companyId, Long fiscalPeriodId, Long accountId);

    List<GlBudgetEntity> findByCompanyIdAndFiscalYearId(Long companyId, Long fiscalYearId);

    List<GlBudgetEntity> findByCompanyIdAndFiscalPeriodId(Long companyId, Long fiscalPeriodId);

    /** Aggregate budget totals by account type for a fiscal year. */
    @Query("""
            SELECT b FROM GlBudgetEntity b
            WHERE b.companyId = :companyId
              AND b.fiscalYearId = :fiscalYearId
              AND b.account.accountType = :accountType
            """)
    List<GlBudgetEntity> findByCompanyYearAndAccountType(
            @Param("companyId") Long companyId,
            @Param("fiscalYearId") Long fiscalYearId,
            @Param("accountType") com.khantrader.erp.gl.entity.GlAccountType accountType);
}
