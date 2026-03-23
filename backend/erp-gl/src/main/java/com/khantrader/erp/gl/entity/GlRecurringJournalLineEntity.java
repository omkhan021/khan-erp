package com.khantrader.erp.gl.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * A single line within a recurring journal template.
 * Amounts may be expressed as a fixed value or a percentage of a base amount.
 */
@Entity
@Table(name = "GL_RECURRING_JOURNAL_LINES")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlRecurringJournalLineEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recurring_journal_id", nullable = false)
    private GlRecurringJournalEntity recurringJournal;

    @Column(name = "line_number", nullable = false, precision = 4)
    private Integer lineNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private GlAccountEntity account;

    @Column(name = "description", length = 500)
    private String description;

    /** Fixed debit amount to post (mutually exclusive with percentage). */
    @Column(name = "fixed_debit_amount", precision = 18, scale = 2)
    private BigDecimal fixedDebitAmount;

    /** Fixed credit amount to post (mutually exclusive with percentage). */
    @Column(name = "fixed_credit_amount", precision = 18, scale = 2)
    private BigDecimal fixedCreditAmount;

    /** Percentage of a base amount (used when amounts are computed dynamically). */
    @Column(name = "percentage", precision = 8, scale = 4)
    private BigDecimal percentage;

    @Column(name = "cost_center", length = 50)
    private String costCenter;

    @Column(name = "department", length = 50)
    private String department;

    @Column(name = "division", length = 50)
    private String division;

    @Column(name = "project_code", length = 50)
    private String projectCode;

    @Column(name = "reference", length = 100)
    private String reference;
}
