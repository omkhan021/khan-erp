package com.khantrader.erp.gl.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Materialised balance snapshot per account per fiscal period.
 * Kept in sync by {@code GlAccountBalanceService} whenever journals are posted.
 * Provides fast reads for trial balance and financial reports.
 */
@Entity
@Table(name = "GL_ACCOUNT_BALANCES", uniqueConstraints = {
        @UniqueConstraint(name = "UQ_GL_BALANCES_PERIOD_ACCOUNT",
                columnNames = {"company_id", "fiscal_period_id", "account_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlAccountBalanceEntity extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(name = "fiscal_period_id", nullable = false)
    private Long fiscalPeriodId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private GlAccountEntity account;

    @Column(name = "opening_balance_dr", precision = 18, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal openingBalanceDr = BigDecimal.ZERO;

    @Column(name = "opening_balance_cr", precision = 18, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal openingBalanceCr = BigDecimal.ZERO;

    @Column(name = "period_debit", precision = 18, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal periodDebit = BigDecimal.ZERO;

    @Column(name = "period_credit", precision = 18, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal periodCredit = BigDecimal.ZERO;

    @Column(name = "closing_balance_dr", precision = 18, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal closingBalanceDr = BigDecimal.ZERO;

    @Column(name = "closing_balance_cr", precision = 18, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal closingBalanceCr = BigDecimal.ZERO;
}
