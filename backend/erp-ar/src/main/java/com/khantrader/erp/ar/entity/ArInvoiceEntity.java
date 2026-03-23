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
 * Represents an Accounts Receivable customer invoice.
 *
 * <p>An invoice moves through the lifecycle: DRAFT → SUBMITTED → APPROVED → POSTED,
 * then to PARTIALLY_RECEIVED or RECEIVED as receipts are allocated against it.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AR_INVOICES", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_AR_INVOICES_NUMBER", columnNames = "invoice_number")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AR_INVOICES", allocationSize = 1)
public class ArInvoiceEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_INVOICES_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_INVOICES_CUSTOMER"))
    private CustomerEntity customer;

    @Column(name = "invoice_number", nullable = false, length = 30)
    private String invoiceNumber;

    /** Customer's own purchase order reference number. */
    @Column(name = "customer_po_no", length = 50)
    private String customerPoNo;

    @Column(name = "invoice_date", nullable = false)
    private LocalDate invoiceDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fiscal_period_id",
            foreignKey = @ForeignKey(name = "FK_AR_INVOICES_FISCAL_PERIOD"))
    private FiscalPeriodEntity fiscalPeriod;

    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @Column(name = "exchange_rate", precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal exchangeRate = BigDecimal.ONE;

    @Column(name = "gross_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal grossAmount = BigDecimal.ZERO;

    @Column(name = "discount_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "net_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal netAmount = BigDecimal.ZERO;

    @Column(name = "received_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal receivedAmount = BigDecimal.ZERO;

    @Column(name = "balance_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal balanceAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    @Builder.Default
    private ArInvoiceStatus status = ArInvoiceStatus.DRAFT;

    @Column(name = "description", length = 500)
    private String description;

    /** Reference to the originating sales order, if applicable. */
    @Column(name = "sales_order_id")
    private Long salesOrderId;

    /** GL journal created when this invoice is posted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_journal_id",
            foreignKey = @ForeignKey(name = "FK_AR_INVOICES_GL_JOURNAL"))
    private GlJournalEntity glJournal;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true,
               fetch = FetchType.LAZY)
    @Builder.Default
    private List<ArInvoiceLineEntity> lines = new ArrayList<>();

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "posted_by", length = 100)
    private String postedBy;

    @Column(name = "posted_at")
    private Instant postedAt;
}
