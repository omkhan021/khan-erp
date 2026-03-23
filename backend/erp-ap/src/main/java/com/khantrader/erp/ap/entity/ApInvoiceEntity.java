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
 * Represents an Accounts Payable vendor invoice.
 *
 * <p>An invoice moves through the lifecycle: DRAFT → SUBMITTED → APPROVED → POSTED,
 * then to PARTIALLY_PAID or PAID as payments are allocated against it.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AP_INVOICES", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_AP_INVOICES_NUMBER", columnNames = "invoice_number")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AP_INVOICES", allocationSize = 1)
public class ApInvoiceEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_INVOICES_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_INVOICES_SUPPLIER"))
    private SupplierEntity supplier;

    @Column(name = "invoice_number", nullable = false, length = 30)
    private String invoiceNumber;

    /** Supplier's own invoice reference number. */
    @Column(name = "supplier_invoice_no", length = 50)
    private String supplierInvoiceNo;

    @Column(name = "invoice_date", nullable = false)
    private LocalDate invoiceDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fiscal_period_id",
            foreignKey = @ForeignKey(name = "FK_AP_INVOICES_FISCAL_PERIOD"))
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

    @Column(name = "paid_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "balance_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal balanceAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ApInvoiceStatus status = ApInvoiceStatus.DRAFT;

    @Column(name = "description", length = 500)
    private String description;

    /** Purchase Order reference number. */
    @Column(name = "po_ref", length = 50)
    private String poRef;

    /** GL journal created when this invoice is posted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_journal_id",
            foreignKey = @ForeignKey(name = "FK_AP_INVOICES_GL_JOURNAL"))
    private GlJournalEntity glJournal;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true,
               fetch = FetchType.LAZY)
    @Builder.Default
    private List<ApInvoiceLineEntity> lines = new ArrayList<>();

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "posted_by", length = 100)
    private String postedBy;

    @Column(name = "posted_at")
    private Instant postedAt;
}
