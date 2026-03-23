package com.khantrader.erp.gl.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Header record for a General Ledger journal entry.
 * Lines are held in {@link GlJournalLineEntity}.
 */
@Entity
@Table(name = "GL_JOURNALS", uniqueConstraints = {
        @UniqueConstraint(name = "UQ_GL_JOURNALS_NUMBER", columnNames = "journal_number")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlJournalEntity extends BaseEntity {

    @Column(name = "journal_number", nullable = false, length = 30)
    private String journalNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "journal_type", length = 30)
    private GlJournalType journalType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    @Builder.Default
    private GlJournalStatus status = GlJournalStatus.DRAFT;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    /** FK to fiscal period master in erp-core. */
    @Column(name = "fiscal_period_id", nullable = false)
    private Long fiscalPeriodId;

    @Column(name = "journal_date", nullable = false)
    private LocalDate journalDate;

    @Column(name = "posting_date")
    private LocalDate postingDate;

    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @Column(name = "exchange_rate", precision = 18, scale = 6)
    @Builder.Default
    private BigDecimal exchangeRate = BigDecimal.ONE;

    @Column(name = "description", length = 500)
    private String description;

    /** Identifier of the originating module (e.g. "AP", "AR", "HR"). */
    @Column(name = "source_module", length = 20)
    private String sourceModule;

    @Column(name = "source_document_type", length = 50)
    private String sourceDocumentType;

    @Column(name = "source_document_id")
    private Long sourceDocumentId;

    @Column(name = "total_debit", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal totalDebit = BigDecimal.ZERO;

    @Column(name = "total_credit", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal totalCredit = BigDecimal.ZERO;

    @Column(name = "is_auto_reverse", nullable = false)
    @Builder.Default
    private Boolean isAutoReverse = false;

    @Column(name = "reverse_date")
    private LocalDate reverseDate;

    /** Points to the original journal when this is a reversal entry. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reversed_journal_id")
    private GlJournalEntity reversedJournal;

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "posted_by", length = 100)
    private String postedBy;

    @Column(name = "posted_at")
    private LocalDateTime postedAt;

    @OneToMany(mappedBy = "journal", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<GlJournalLineEntity> lines = new ArrayList<>();

    // ------------------------------------------------------------------ helpers

    public void addLine(GlJournalLineEntity line) {
        lines.add(line);
        line.setJournal(this);
    }

    public void removeLine(GlJournalLineEntity line) {
        lines.remove(line);
        line.setJournal(null);
    }
}
