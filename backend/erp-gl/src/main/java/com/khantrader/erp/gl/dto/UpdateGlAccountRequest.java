package com.khantrader.erp.gl.dto;

import com.khantrader.erp.gl.entity.GlAccountType;
import com.khantrader.erp.gl.entity.GlNormalBalance;
import jakarta.validation.constraints.Size;

/**
 * Request body for partial update of a GL account.
 * All fields are optional — only non-null values are applied.
 */
public record UpdateGlAccountRequest(

        @Size(max = 200, message = "Account name must not exceed 200 characters")
        String accountName,

        GlAccountType accountType,

        GlNormalBalance normalBalance,

        Long parentAccountId,

        @Size(max = 3)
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
