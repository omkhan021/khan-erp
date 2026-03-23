package com.khantrader.erp.gl.dto;

import com.khantrader.erp.gl.entity.GlAccountType;
import com.khantrader.erp.gl.entity.GlNormalBalance;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating a new GL account.
 */
public record CreateGlAccountRequest(

        @NotBlank(message = "Account code is required")
        @Size(max = 20, message = "Account code must not exceed 20 characters")
        String accountCode,

        @NotBlank(message = "Account name is required")
        @Size(max = 200, message = "Account name must not exceed 200 characters")
        String accountName,

        @NotNull(message = "Account type is required")
        GlAccountType accountType,

        @NotNull(message = "Normal balance is required")
        GlNormalBalance normalBalance,

        /** Optional parent account ID for hierarchical chart of accounts. */
        Long parentAccountId,

        @Size(max = 3, message = "Currency code must be 3 characters")
        String currencyCode,

        Boolean isHeader,

        Boolean allowDirectPosting,

        String segment1,
        String segment2,
        String segment3,
        String segment4,
        String segment5,

        @Size(max = 500)
        String notes
) {}
