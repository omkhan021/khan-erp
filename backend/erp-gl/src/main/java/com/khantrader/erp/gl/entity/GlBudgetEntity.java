package com.khantrader.erp.gl.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Budget allocation per company / fiscal period / account combination.
 */
@Entity
@Table(name = "GL_BUDGETS", uniqueConstraints = {
        @UniqueConstraint(name = "UQ_GL_BUDGETS_PERIOD_ACCOUNT",
                columnNames = {"company_id", "fiscal_period_id", "account_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlBudgetEntity extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(name = "fiscal_year_id", nullable = false)
    private Long fiscalYearId;

    @Column(name = "fiscal_period_id", nullable = false)
    private Long fiscalPeriodId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private GlAccountEntity account;

    @Column(name = "budget_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal budgetAmount = BigDecimal.ZERO;

    @Column(name = "revised_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal revisedAmount = BigDecimal.ZERO;

    @Column(name = "budget_type", length = 20, nullable = false)
    @Builder.Default
    private String budgetType = "ANNUAL";

    @Column(name = "notes", length = 500)
    private String notes;
}
