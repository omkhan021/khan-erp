package com.khantrader.erp.ar.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a customer credit note in the Accounts Receivable module.
 *
 * <p>Credit notes are issued to customers to correct overbilling or acknowledge
 * returns. They can be applied against outstanding invoices to reduce the balance.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AR_CREDIT_NOTES", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_AR_CREDIT_NOTES_NUMBER",
                        columnNames = "credit_note_number")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AR_CREDIT_NOTES", allocationSize = 1)
public class ArCreditNoteEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_CREDIT_NOTES_COMPANY"))
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_CREDIT_NOTES_CUSTOMER"))
    private CustomerEntity customer;

    @Column(name = "credit_note_number", nullable = false, length = 30)
    private String creditNoteNumber;

    @Column(name = "credit_note_date", nullable = false)
    private LocalDate creditNoteDate;

    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "reason", length = 500)
    private String reason;

    /**
     * Status. Acceptable values: DRAFT, POSTED, APPLIED, CANCELLED.
     */
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "DRAFT";

    /** The original invoice this credit note was raised against, if applicable. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_invoice_id",
            foreignKey = @ForeignKey(name = "FK_AR_CREDIT_NOTES_INVOICE"))
    private ArInvoiceEntity originalInvoice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gl_journal_id",
            foreignKey = @ForeignKey(name = "FK_AR_CREDIT_NOTES_GL_JOURNAL"))
    private GlJournalEntity glJournal;
}
