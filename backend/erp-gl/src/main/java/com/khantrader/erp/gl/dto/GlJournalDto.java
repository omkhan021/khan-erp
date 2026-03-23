package com.khantrader.erp.gl.dto;

import com.khantrader.erp.gl.entity.GlJournalStatus;
import com.khantrader.erp.gl.entity.GlJournalType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Full read view of a GL journal including all lines.
 */
public record GlJournalDto(
        Long id,
        String journalNumber,
        GlJournalType journalType,
        GlJournalStatus status,
        Long companyId,
        Long fiscalPeriodId,
        LocalDate journalDate,
        LocalDate postingDate,
        String currencyCode,
        BigDecimal exchangeRate,
        String description,
        String sourceModule,
        String sourceDocumentType,
        Long sourceDocumentId,
        BigDecimal totalDebit,
        BigDecimal totalCredit,
        Boolean isAutoReverse,
        LocalDate reverseDate,
        Long reversedJournalId,
        String reversedJournalNumber,
        String approvedBy,
        LocalDateTime approvedAt,
        String postedBy,
        LocalDateTime postedAt,
        List<GlJournalLineDto> lines,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
