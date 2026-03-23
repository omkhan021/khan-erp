package com.khantrader.erp.ap.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a Post-Dated Cheque (PDC) issued to a vendor as a payable instrument.
 *
 * <p>PDCs are tracked from issuance through presentation, clearance, or bounce.
 * When a cheque is presented and cleared, a corresponding {@link ApPaymentEntity}
 * is created and linked to this record.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AP_PDC", schema = "ERP")
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AP_PDC", allocationSize = 1)
public class ApPdcEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_PDC_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_PDC_SUPPLIER"))
    private SupplierEntity supplier;

    @Column(name = "cheque_number", nullable = false, length = 50)
    private String chequeNumber;

    @Column(name = "bank_name", nullable = false, length = 100)
    private String bankName;

    @Column(name = "cheque_date", nullable = false)
    private LocalDate chequeDate;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ApPdcStatus status = ApPdcStatus.PENDING;

    @Column(name = "description", length = 200)
    private String description;

    /** Payment record created when this cheque is presented and cleared. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id",
            foreignKey = @ForeignKey(name = "FK_AP_PDC_PAYMENT"))
    private ApPaymentEntity payment;

    /** Whether a maturity reminder notification has been sent. */
    @Column(name = "maturity_reminder_sent", nullable = false)
    @Builder.Default
    private Boolean maturityReminderSent = false;
}
