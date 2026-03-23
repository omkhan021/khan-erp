package com.khantrader.erp.ap.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Represents a vendor/supplier in the Accounts Payable module.
 *
 * <p>Suppliers are scoped to a company. Each supplier has an AP control GL account
 * used for all payable postings and an optional credit limit for procurement control.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "AP_SUPPLIERS", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_AP_SUPPLIERS_CODE_COMPANY",
                        columnNames = {"company_id", "supplier_code"})
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.SEQ_AP_SUPPLIERS", allocationSize = 1)
public class SupplierEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false,
            foreignKey = @ForeignKey(name = "FK_AP_SUPPLIERS_COMPANY"))
    private CompanyEntity company;

    @Column(name = "supplier_code", nullable = false, length = 20)
    private String supplierCode;

    @Column(name = "supplier_name", nullable = false, length = 200)
    private String supplierName;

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

    /** The AP control GL account used for payable postings for this supplier. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ap_control_account_id",
            foreignKey = @ForeignKey(name = "FK_AP_SUPPLIERS_GL_ACCOUNT"))
    private GlAccountEntity apControlAccount;

    @Column(name = "credit_limit", precision = 18, scale = 2)
    private BigDecimal creditLimit;

    /** Whether this supplier acts as a withholding tax agent. */
    @Column(name = "is_withholding_agent", nullable = false)
    @Builder.Default
    private Boolean isWithholdingAgent = false;

    @Column(name = "notes", length = 1000)
    private String notes;
}
