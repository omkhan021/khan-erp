package com.khantrader.erp.ap.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents an advance payment made to a vendor before receiving goods or services.
 *
 * <p>The prepayment is recorded as an asset until it is applied against an invoice.
 * The {@code remainingAmount} is the unapplied portion of the prepayment.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AP_PREPAYMENTS", schema = "ERP")
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AP_PREPAYMENTS", allocationSize = 1)
public class ApPrepaymentEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_PREPAYMENTS_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_PREPAYMENTS_SUPPLIER"))
    private SupplierEntity supplier;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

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

    /** Remaining unapplied amount (amount - adjustedAmount). */
    @Column(name = "remaining_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal remainingAmount = BigDecimal.ZERO;

    /** Prepayment asset GL account. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_account_id",
            foreignKey = @ForeignKey(name = "FK_AP_PREPAYMENTS_GL_ACCOUNT"))
    private GlAccountEntity glAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_journal_id",
            foreignKey = @ForeignKey(name = "FK_AP_PREPAYMENTS_GL_JOURNAL"))
    private GlJournalEntity glJournal;
}
