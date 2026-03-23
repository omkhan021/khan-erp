package com.khantrader.erp.gl.dto;

import com.khantrader.erp.gl.entity.GlJournalType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request body for creating a GL journal entry.
 */
public record CreateJournalRequest(

        @NotNull(message = "Journal type is required")
        GlJournalType journalType,

        @NotNull(message = "Fiscal period ID is required")
        Long fiscalPeriodId,

        @NotNull(message = "Journal date is required")
        LocalDate journalDate,

        @Size(max = 3)
        String currencyCode,

        BigDecimal exchangeRate,

        @Size(max = 500)
        String description,

        @Size(max = 20)
        String sourceModule,

        @Size(max = 50)
        String sourceDocumentType,

        Long sourceDocumentId,

        Boolean isAutoReverse,

        LocalDate reverseDate,

        @NotEmpty(message = "Journal must have at least one line")
        @Valid
        List<JournalLineRequest> lines
) {}
