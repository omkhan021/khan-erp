package com.khantrader.erp.ap.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * A single line item on an Accounts Payable vendor invoice.
 *
 * <p>Each line references an expense GL account, enabling the GL posting service
 * to debit the correct expense accounts when the invoice is posted.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AP_INVOICE_LINES", schema = "ERP")
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AP_INVOICE_LINES", allocationSize = 1)
public class ApInvoiceLineEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_INV_LINES_INVOICE"))
    private ApInvoiceEntity invoice;

    @Column(name = "line_number", nullable = false)
    private Integer lineNumber;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Column(name = "quantity", precision = 18, scale = 4)
    @Builder.Default
    private BigDecimal quantity = BigDecimal.ONE;

    @Column(name = "unit_price", precision = 18, scale = 4)
    @Builder.Default
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "discount_pct", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal discountPct = BigDecimal.ZERO;

    @Column(name = "tax_code", length = 20)
    private String taxCode;

    @Column(name = "tax_rate", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Column(name = "tax_amount", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "line_total", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal lineTotal = BigDecimal.ZERO;

    /** Expense GL account to debit when this invoice is posted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_account_id",
            foreignKey = @ForeignKey(name = "FK_AP_INV_LINES_GL_ACCOUNT"))
    private GlAccountEntity glAccount;

    @Column(name = "cost_center", length = 50)
    private String costCenter;

    @Column(name = "department", length = 50)
    private String department;

    @Column(name = "project_code", length = 50)
    private String projectCode;

    /** Purchase order line reference. */
    @Column(name = "po_line_ref", length = 50)
    private String poLineRef;
}
