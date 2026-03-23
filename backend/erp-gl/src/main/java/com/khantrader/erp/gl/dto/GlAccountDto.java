package com.khantrader.erp.gl.dto;

import com.khantrader.erp.gl.entity.GlAccountType;
import com.khantrader.erp.gl.entity.GlNormalBalance;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Read-only view of a GL account, including child hierarchy for tree responses.
 */
public record GlAccountDto(
        Long id,
        String accountCode,
        String accountName,
        GlAccountType accountType,
        GlNormalBalance normalBalance,
        Long parentAccountId,
        String parentAccountCode,
        Long companyId,
        String currencyCode,
        Boolean isHeader,
        Boolean allowDirectPosting,
        Integer level,
        String segment1,
        String segment2,
        String segment3,
        String segment4,
        String segment5,
        BigDecimal openingBalanceDr,
        BigDecimal openingBalanceCr,
        BigDecimal ytdBalanceDr,
        BigDecimal ytdBalanceCr,
        String notes,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<GlAccountDto> children
) {}
