package com.khantrader.erp.ap.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.entity.FiscalPeriodEntity;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a vendor payment in the Accounts Payable module.
 *
 * <p>A payment can be allocated across one or more invoices via
 * {@link ApPaymentAllocationEntity} records. When posted, the GL is updated to
 * debit the AP control account and credit the bank/cash account.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AP_PAYMENTS", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_AP_PAYMENTS_NUMBER", columnNames = "payment_number")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AP_PAYMENTS", allocationSize = 1)
public class ApPaymentEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_PAYMENTS_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_PAYMENTS_SUPPLIER"))
    private SupplierEntity supplier;

    @Column(name = "payment_number", nullable = false, length = 30)
    private String paymentNumber;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fiscal_period_id",
            foreignKey = @ForeignKey(name = "FK_AP_PAYMENTS_FISCAL_PERIOD"))
    private FiscalPeriodEntity fiscalPeriod;

    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @Column(name = "exchange_rate", precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal exchangeRate = BigDecimal.ONE;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private ApPaymentMethod paymentMethod;

    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(name = "cheque_number", length = 50)
    private String chequeNumber;

    @Column(name = "cheque_date")
    private LocalDate chequeDate;

    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ApPaymentStatus status = ApPaymentStatus.DRAFT;

    /** GL journal created when this payment is posted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_journal_id",
            foreignKey = @ForeignKey(name = "FK_AP_PAYMENTS_GL_JOURNAL"))
    private GlJournalEntity glJournal;

    @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL, orphanRemoval = true,
               fetch = FetchType.LAZY)
    @Builder.Default
    private List<ApPaymentAllocationEntity> allocations = new ArrayList<>();

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "posted_by", length = 100)
    private String postedBy;

    @Column(name = "posted_at")
    private Instant postedAt;
}
