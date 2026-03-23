package com.khantrader.erp.ar.entity;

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
 * Represents a customer receipt in the Accounts Receivable module.
 *
 * <p>A receipt records money collected from a customer and is allocated
 * against one or more outstanding invoices via {@link ArReceiptAllocationEntity}.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AR_RECEIPTS", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_AR_RECEIPTS_NUMBER", columnNames = "receipt_number")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AR_RECEIPTS", allocationSize = 1)
public class ArReceiptEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_RECEIPTS_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_RECEIPTS_CUSTOMER"))
    private CustomerEntity customer;

    @Column(name = "receipt_number", nullable = false, length = 30)
    private String receiptNumber;

    @Column(name = "receipt_date", nullable = false)
    private LocalDate receiptDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fiscal_period_id",
            foreignKey = @ForeignKey(name = "FK_AR_RECEIPTS_FISCAL_PERIOD"))
    private FiscalPeriodEntity fiscalPeriod;

    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @Column(name = "exchange_rate", precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal exchangeRate = BigDecimal.ONE;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "receipt_method", nullable = false, length = 20)
    private ArReceiptMethod receiptMethod;

    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(name = "cheque_number", length = 50)
    private String chequeNumber;

    @Column(name = "cheque_date")
    private LocalDate chequeDate;

    @Column(name = "description", length = 500)
    private String description;

    /**
     * Processing status. Acceptable values: DRAFT, APPROVED, POSTED, CANCELLED.
     */
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "DRAFT";

    /** GL journal created when this receipt is posted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_journal_id",
            foreignKey = @ForeignKey(name = "FK_AR_RECEIPTS_GL_JOURNAL"))
    private GlJournalEntity glJournal;

    @OneToMany(mappedBy = "receipt", cascade = CascadeType.ALL, orphanRemoval = true,
               fetch = FetchType.LAZY)
    @Builder.Default
    private List<ArReceiptAllocationEntity> allocations = new ArrayList<>();

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "posted_by", length = 100)
    private String postedBy;

    @Column(name = "posted_at")
    private Instant postedAt;
}
