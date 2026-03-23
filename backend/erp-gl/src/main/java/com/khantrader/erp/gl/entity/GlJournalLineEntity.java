package com.khantrader.erp.gl.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Individual debit/credit line within a {@link GlJournalEntity}.
 */
@Entity
@Table(name = "GL_JOURNAL_LINES")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlJournalLineEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "journal_id", nullable = false)
    private GlJournalEntity journal;

    @Column(name = "line_number", nullable = false, precision = 4)
    private Integer lineNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private GlAccountEntity account;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "debit_amount", precision = 18, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal debitAmount = BigDecimal.ZERO;

    @Column(name = "credit_amount", precision = 18, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal creditAmount = BigDecimal.ZERO;

    /** Debit amount converted to the company's base currency. */
    @Column(name = "base_debit_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal baseDebitAmount = BigDecimal.ZERO;

    /** Credit amount converted to the company's base currency. */
    @Column(name = "base_credit_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal baseCreditAmount = BigDecimal.ZERO;

    @Column(name = "cost_center", length = 50)
    private String costCenter;

    @Column(name = "department", length = 50)
    private String department;

    @Column(name = "division", length = 50)
    private String division;

    @Column(name = "project_code", length = 50)
    private String projectCode;

    @Column(name = "tax_code", length = 20)
    private String taxCode;

    @Column(name = "reference", length = 100)
    private String reference;
}
