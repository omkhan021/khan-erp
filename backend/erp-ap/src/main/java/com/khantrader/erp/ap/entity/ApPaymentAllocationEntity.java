package com.khantrader.erp.ap.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Links a vendor payment to an invoice for partial or full settlement.
 *
 * <p>The sum of all allocation amounts for a payment must not exceed the payment amount.
 * Each allocation reduces the corresponding invoice's {@code balanceAmount}.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AP_PAYMENT_ALLOCATIONS", schema = "ERP")
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AP_PAYMENT_ALLOCS", allocationSize = 1)
public class ApPaymentAllocationEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_PAY_ALLOC_PAYMENT"))
    private ApPaymentEntity payment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_PAY_ALLOC_INVOICE"))
    private ApInvoiceEntity invoice;

    @Column(name = "allocated_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal allocatedAmount;

    @Column(name = "allocation_date")
    private LocalDate allocationDate;
}
