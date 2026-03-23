package com.khantrader.erp.gl.entity;

import com.khantrader.erp.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a General Ledger account in the chart of accounts.
 * Supports multi-level hierarchy via parent_account self-reference.
 */
@Entity
@Table(name = "GL_ACCOUNTS", uniqueConstraints = {
        @UniqueConstraint(name = "UQ_GL_ACCOUNTS_CODE_COMPANY",
                columnNames = {"account_code", "company_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GlAccountEntity extends BaseEntity {

    @Column(name = "account_code", nullable = false, length = 20)
    private String accountCode;

    @Column(name = "account_name", nullable = false, length = 200)
    private String accountName;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", length = 20)
    private GlAccountType accountType;

    @Enumerated(EnumType.STRING)
    @Column(name = "normal_balance", length = 10)
    private GlNormalBalance normalBalance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_account_id")
    private GlAccountEntity parentAccount;

    @OneToMany(mappedBy = "parentAccount", fetch = FetchType.LAZY)
    @Builder.Default
    private List<GlAccountEntity> childAccounts = new ArrayList<>();

    /** FK to company (stored as raw ID; company entity lives in erp-core). */
    @Column(name = "company_id", nullable = false)
    private Long companyId;

    /** FK to currency master (e.g. "USD", "PKR"). */
    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    /**
     * Header accounts cannot be directly posted to; they aggregate child balances.
     */
    @Column(name = "is_header", nullable = false)
    @Builder.Default
    private Boolean isHeader = false;

    @Column(name = "allow_direct_posting", nullable = false)
    @Builder.Default
    private Boolean allowDirectPosting = true;

    /** Hierarchy level (1 = root, incrementing downward). */
    @Column(name = "level", precision = 2)
    private Integer level;

    // Analytical segments for cost-centre / division reporting
    @Column(name = "segment1", length = 50)
    private String segment1;

    @Column(name = "segment2", length = 50)
    private String segment2;

    @Column(name = "segment3", length = 50)
    private String segment3;

    @Column(name = "segment4", length = 50)
    private String segment4;

    @Column(name = "segment5", length = 50)
    private String segment5;

    @Column(name = "opening_balance_dr", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal openingBalanceDr = BigDecimal.ZERO;

    @Column(name = "opening_balance_cr", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal openingBalanceCr = BigDecimal.ZERO;

    /** Year-to-date debit movements — updated on each posting. */
    @Column(name = "ytd_balance_dr", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal ytdBalanceDr = BigDecimal.ZERO;

    /** Year-to-date credit movements — updated on each posting. */
    @Column(name = "ytd_balance_cr", precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal ytdBalanceCr = BigDecimal.ZERO;

    @Column(name = "notes", length = 500)
    private String notes;
}
