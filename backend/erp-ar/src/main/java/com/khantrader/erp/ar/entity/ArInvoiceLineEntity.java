package com.khantrader.erp.ar.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Represents a single line item on an AR customer invoice.
 *
 * <p>Each line carries its own revenue GL account, tax details, and computed totals.
 * Line totals roll up to the parent {@link ArInvoiceEntity}.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AR_INVOICE_LINES", schema = "ERP")
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AR_INVOICE_LINES", allocationSize = 1)
public class ArInvoiceLineEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_INV_LINES_INVOICE"))
    private ArInvoiceEntity invoice;

    @Column(name = "line_number", nullable = false)
    private Integer lineNumber;

    @Column(name = "item_code", length = 50)
    private String itemCode;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Column(name = "quantity", precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit_price", precision = 18, scale = 4)
    private BigDecimal unitPrice;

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

    /** Total for this line inclusive of tax but net of discount. */
    @Column(name = "line_total", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal lineTotal = BigDecimal.ZERO;

    /** Revenue GL account to credit when this invoice is posted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_account_id",
            foreignKey = @ForeignKey(name = "FK_AR_INV_LINES_GL_ACCOUNT"))
    private GlAccountEntity glAccount;

    @Column(name = "cost_center", length = 50)
    private String costCenter;

    @Column(name = "department", length = 50)
    private String department;
}
