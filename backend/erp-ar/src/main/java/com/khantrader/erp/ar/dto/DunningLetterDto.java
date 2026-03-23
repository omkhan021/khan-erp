package com.khantrader.erp.ar.dto;

import com.khantrader.erp.ar.entity.DunningLevel;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Data transfer object representing a dunning letter for API responses.
 */
public record DunningLetterDto(
        Long dunningId,
        Long customerId,
        String customerName,
        LocalDate generatedDate,
        DunningLevel dunningLevel,
        BigDecimal totalOverdue,
        boolean sentByEmail,
        Instant emailSentAt
) {}
