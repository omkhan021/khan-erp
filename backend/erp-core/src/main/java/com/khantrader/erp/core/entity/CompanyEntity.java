package com.khantrader.erp.core.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

/**
 * Represents a legal company or business entity within the Khan Trader ERP system.
 *
 * <p>A company is the top-level organisational unit. All financial transactions,
 * fiscal years, and master data are scoped to a specific company, enabling
 * multi-company operation from a single ERP instance.</p>
 *
 * <p>The {@code baseCurrency} field stores the ISO 4217 currency code (e.g., {@code PKR})
 * used as the functional currency for all financial reporting within this company.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "companies", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_companies_name", columnNames = "name")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.seq_companies", allocationSize = 1)
public class CompanyEntity extends BaseEntity {

    /**
     * Full legal name of the company.
     */
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    /**
     * Registered address of the company.
     */
    @Column(name = "address", length = 500)
    private String address;

    /**
     * ISO 4217 currency code for the company's functional/base currency (e.g., {@code PKR}, {@code USD}).
     */
    @Column(name = "base_currency", nullable = false, length = 3)
    private String baseCurrency;

    /**
     * The month number (1–12) on which the company's fiscal year starts.
     * For example, {@code 7} means the fiscal year runs from July to June.
     */
    @Column(name = "fiscal_year_start_month", nullable = false)
    private Integer fiscalYearStartMonth;

    /**
     * Tax registration number (e.g., NTN in Pakistan).
     */
    @Column(name = "tax_registration_number", length = 50)
    private String taxRegistrationNumber;

    /**
     * Phone number of the company.
     */
    @Column(name = "phone", length = 20)
    private String phone;

    /**
     * Email address of the company.
     */
    @Column(name = "email", length = 100)
    private String email;
}
