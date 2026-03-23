package com.khantrader.erp.ar.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Represents a dunning letter generated for a customer with overdue invoices.
 *
 * <p>Dunning letters escalate through three levels based on how long invoices
 * have been overdue. Each letter record stores the aggregated overdue amount
 * and a comma-separated list of the affected invoice IDs.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AR_DUNNING_LETTERS", schema = "ERP")
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AR_DUNNING", allocationSize = 1)
public class ArDunningLetterEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_DUNNING_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_DUNNING_CUSTOMER"))
    private CustomerEntity customer;

    @Column(name = "generated_date", nullable = false)
    private LocalDate generatedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "dunning_level", nullable = false, length = 10)
    private DunningLevel dunningLevel;

    @Column(name = "total_overdue", precision = 18, scale = 2)
    private BigDecimal totalOverdue;

    /** Comma-separated list of overdue invoice IDs included in this letter. */
    @Column(name = "overdue_invoice_ids", length = 2000)
    private String overdueInvoiceIds;

    @Column(name = "sent_by_email", nullable = false)
    @Builder.Default
    private Boolean sentByEmail = false;

    @Column(name = "email_sent_at")
    private Instant emailSentAt;

    @Column(name = "generated_by", length = 100)
    private String generatedBy;
}
