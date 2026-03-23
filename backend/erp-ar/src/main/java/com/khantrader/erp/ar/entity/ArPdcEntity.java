package com.khantrader.erp.ar.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a Post-Dated Cheque (PDC) received from a customer.
 *
 * <p>PDCs are tracked from receipt through deposit, clearance, or bounce.
 * When a cheque is deposited and cleared, a corresponding {@link ArReceiptEntity}
 * is created and linked to this record.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AR_PDC", schema = "ERP")
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AR_PDC", allocationSize = 1)
public class ArPdcEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_PDC_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_PDC_CUSTOMER"))
    private CustomerEntity customer;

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
    private ArPdcStatus status = ArPdcStatus.PENDING;

    @Column(name = "description", length = 200)
    private String description;

    /** Receipt record created when this cheque is deposited and cleared. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receipt_id",
            foreignKey = @ForeignKey(name = "FK_AR_PDC_RECEIPT"))
    private ArReceiptEntity receipt;

    /** Whether a deposit reminder notification has been sent. */
    @Column(name = "deposit_reminder_sent", nullable = false)
    @Builder.Default
    private Boolean depositReminderSent = false;
}
