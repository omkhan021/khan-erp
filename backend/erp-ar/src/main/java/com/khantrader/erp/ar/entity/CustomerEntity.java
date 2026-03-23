package com.khantrader.erp.ar.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a customer in the Accounts Receivable module.
 *
 * <p>Customers are scoped to a company. Each customer has an AR control GL account
 * used for all receivable postings and an optional credit limit for sales control.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AR_CUSTOMERS", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_AR_CUSTOMERS_CODE_COMPANY",
                        columnNames = {"company_id", "customer_code"})
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AR_CUSTOMERS", allocationSize = 1)
public class CustomerEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AR_CUSTOMERS_COMPANY"))
    private CompanyEntity company;

    @Column(name = "customer_code", nullable = false, length = 20)
    private String customerCode;

    @Column(name = "customer_name", nullable = false, length = 200)
    private String customerName;

    @Column(name = "contact_person", length = 100)
    private String contactPerson;

    @Column(name = "phone", length = 50)
    private String phone;

    @Column(name = "email", length = 200)
    private String email;

    @Column(name = "address_line1", length = 200)
    private String addressLine1;

    @Column(name = "address_line2", length = 200)
    private String addressLine2;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "country", length = 100)
    private String country;

    /** National Tax Number (NTN) for Pakistan tax compliance. */
    @Column(name = "ntn_no", length = 50)
    private String ntnNo;

    /** Sales Tax Registration Number. */
    @Column(name = "str_no", length = 50)
    private String strNo;

    /**
     * Payment terms code. Acceptable values: NET15, NET30, NET45, NET60, IMMEDIATE.
     * Defaults to NET30.
     */
    @Column(name = "payment_terms", length = 20)
    @Builder.Default
    private String paymentTerms = "NET30";

    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    /** The AR control GL account used for receivable postings for this customer. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ar_control_account_id",
            foreignKey = @ForeignKey(name = "FK_AR_CUSTOMERS_GL_ACCOUNT"))
    private GlAccountEntity arControlAccount;

    @Column(name = "credit_limit", precision = 18, scale = 2)
    private BigDecimal creditLimit;

    @Column(name = "credit_days")
    @Builder.Default
    private Integer creditDays = 30;

    /** Date on which aging was last computed for this customer. */
    @Column(name = "last_aging_date")
    private LocalDate lastAgingDate;

    /** Rolling average number of days taken by this customer to pay invoices. */
    @Column(name = "avg_days_to_pay", precision = 10, scale = 2)
    private BigDecimal avgDaysToPay;

    /** Rolling average outstanding balance for this customer. */
    @Column(name = "avg_outstanding", precision = 18, scale = 2)
    private BigDecimal avgOutstanding;

    /** Future FK to HR employees table — identifies the assigned sales representative. */
    @Column(name = "sales_rep_id")
    private Long salesRepId;

    @Column(name = "notes", length = 1000)
    private String notes;
}
