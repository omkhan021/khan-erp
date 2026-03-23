package com.khantrader.erp.core.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * Represents a fiscal (accounting) year for a specific company in the ERP system.
 *
 * <p>A fiscal year groups together a set of {@link FiscalPeriodEntity} records and
 * controls whether postings are permitted. Only years with status {@code OPEN} accept
 * new journal entries. Once {@code CLOSED}, all associated periods are locked.</p>
 *
 * <p>Each company may have multiple fiscal years but only one {@code OPEN} year
 * at a time. The year name (e.g., {@code "FY-2024-25"}) is unique per company.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "fiscal_years", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_fiscal_years_company_name",
                        columnNames = {"company_id", "year_name"})
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.seq_fiscal_years", allocationSize = 1)
public class FiscalYearEntity extends BaseEntity {

    /**
     * The company this fiscal year belongs to.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_fiscal_year_company"))
    private CompanyEntity company;

    /**
     * Human-readable name of the fiscal year (e.g., {@code "FY-2024-25"}).
     * Unique within the scope of a single company.
     */
    @Column(name = "year_name", nullable = false, length = 20)
    private String yearName;

    /**
     * The first day of this fiscal year (inclusive).
     */
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    /**
     * The last day of this fiscal year (inclusive).
     */
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    /**
     * Lifecycle status of the fiscal year.
     * {@code OPEN} — accepts new postings.
     * {@code CLOSED} — all periods are locked; no new postings allowed.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private FiscalYearStatus status;

    /**
     * Enumeration of possible lifecycle states for a fiscal year.
     */
    public enum FiscalYearStatus {
        /** Fiscal year is active and accepts postings. */
        OPEN,
        /** Fiscal year is permanently closed; no postings allowed. */
        CLOSED
    }
}
