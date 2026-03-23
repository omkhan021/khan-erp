package com.khantrader.erp.ar.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents the allocation of a specific receipt amount against a customer invoice.
 *
 * <p>Multiple allocations can be created per receipt, allowing a single receipt to
 * settle several invoices. The sum of allocated amounts must not exceed the receipt total.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AR_RECEIPT_ALLOCATIONS", schema = "ERP")
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AR_RECEIPT_ALLOCS", allocationSize = 1)
public class ArReceiptAllocationEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receipt_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_RECEIPT_ALLOCS_RECEIPT"))
    private ArReceiptEntity receipt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_RECEIPT_ALLOCS_INVOICE"))
    private ArInvoiceEntity invoice;

    @Column(name = "allocated_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal allocatedAmount;

    @Column(name = "allocation_date")
    private LocalDate allocationDate;
}
