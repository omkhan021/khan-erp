package com.khantrader.erp.gl.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Template for journals that must be generated automatically on a schedule
 * (e.g. monthly rent accruals).
 */
@Entity
@Table(name = "GL_RECURRING_JOURNALS")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlRecurringJournalEntity extends BaseEntity {

    @Column(name = "template_name", nullable = false, length = 100)
    private String templateName;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    /** MONTHLY, QUARTERLY, ANNUALLY */
    @Column(name = "frequency", length = 20, nullable = false)
    private String frequency;

    @Column(name = "next_run_date")
    private LocalDate nextRunDate;

    @Column(name = "last_run_date")
    private LocalDate lastRunDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "journal_type", length = 30)
    private GlJournalType journalType;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @OneToMany(mappedBy = "recurringJournal", cascade = CascadeType.ALL,
               orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<GlRecurringJournalLineEntity> lines = new ArrayList<>();

    public void addLine(GlRecurringJournalLineEntity line) {
        lines.add(line);
        line.setRecurringJournal(this);
    }
}
