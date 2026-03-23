package com.khantrader.erp.core.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * Represents a single accounting period (e.g., a month) within a {@link FiscalYearEntity}.
 *
 * <p>Fiscal periods are the granular control points for posting transactions.
 * A period must be {@code OPEN} for new journal entries to be accepted.
 * Periods can also be designated as adjusting periods (used for year-end adjustments)
 * or closing periods (used for the formal close process).</p>
 *
 * <p>Typically a fiscal year has 12 regular periods plus one or more adjusting/closing
 * periods. The {@code periodNumber} determines the ordering within a year.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "fiscal_periods", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_fiscal_periods_year_number",
                        columnNames = {"fiscal_year_id", "period_number"})
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.seq_fiscal_periods", allocationSize = 1)
public class FiscalPeriodEntity extends BaseEntity {

    /**
     * The fiscal year this period belongs to.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fiscal_year_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_fiscal_period_year"))
    private FiscalYearEntity fiscalYear;

    /**
     * Sequential number of this period within its fiscal year (1-based).
     * Regular periods are numbered 1–12; adjusting/closing periods follow.
     */
    @Column(name = "period_number", nullable = false)
    private Integer periodNumber;

    /**
     * The first day of this period (inclusive).
     */
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    /**
     * The last day of this period (inclusive).
     */
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    /**
     * Lifecycle status controlling whether postings are accepted.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private FiscalPeriodStatus status;

    /**
     * Indicates whether this is an adjusting period used for year-end adjustments.
     * Adjusting periods allow entries after the regular period close.
     */
    @Column(name = "is_adjusting", nullable = false)
    private boolean adjusting = false;

    /**
     * Indicates whether this is the formal closing period used for retained-earnings
     * and income-summary closing entries.
     */
    @Column(name = "is_closing", nullable = false)
    private boolean closing = false;

    /**
     * Lifecycle states for a fiscal period.
     */
    public enum FiscalPeriodStatus {
        /** Period is open for postings. */
        OPEN,
        /** Period is closed; no new postings allowed. */
        CLOSED
    }
}
