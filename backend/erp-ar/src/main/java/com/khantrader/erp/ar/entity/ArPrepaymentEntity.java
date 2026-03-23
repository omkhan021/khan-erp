package com.khantrader.erp.ar.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents an advance payment received from a customer before invoices are raised.
 *
 * <p>The prepayment is recorded as a liability (deferred revenue) until it is applied
 * against a customer invoice. The {@code adjustedAmount} tracks how much has been applied.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AR_PREPAYMENTS", schema = "ERP")
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AR_PREPAYMENTS", allocationSize = 1)
public class ArPrepaymentEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_PREPAYMENTS_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_PREPAYMENTS_CUSTOMER"))
    private CustomerEntity customer;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @Column(name = "receipt_date", nullable = false)
    private LocalDate receiptDate;

    @Column(name = "description", length = 500)
    private String description;

    /**
     * Application status. Acceptable values: OPEN, PARTIALLY_APPLIED, APPLIED.
     */
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "OPEN";

    /** Total amount applied against invoices so far. */
    @Column(name = "adjusted_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal adjustedAmount = BigDecimal.ZERO;

    /** Prepayment liability GL account (deferred revenue). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_account_id",
            foreignKey = @ForeignKey(name = "FK_AR_PREPAYMENTS_GL_ACCOUNT"))
    private GlAccountEntity glAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_journal_id",
            foreignKey = @ForeignKey(name = "FK_AR_PREPAYMENTS_GL_JOURNAL"))
    private GlJournalEntity glJournal;
}
