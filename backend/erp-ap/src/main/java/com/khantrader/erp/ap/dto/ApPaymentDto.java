package com.khantrader.erp.ap.dto;

import com.khantrader.erp.ap.entity.ApPaymentMethod;
import com.khantrader.erp.ap.entity.ApPaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Read DTO for an AP payment.
 */
public record ApPaymentDto(
        Long paymentId,
        Long companyId,
        Long supplierId,
        String supplierName,
        String paymentNumber,
        LocalDate paymentDate,
        Long fiscalPeriodId,
        String currencyCode,
        BigDecimal exchangeRate,
        BigDecimal amount,
        ApPaymentMethod paymentMethod,
        String bankName,
        String chequeNumber,
        LocalDate chequeDate,
        String description,
        ApPaymentStatus status,
        Long glJournalId,
        List<AllocationDto> allocations,
        String approvedBy,
        Instant approvedAt,
        String postedBy,
        Instant postedAt,
        Instant createdAt,
        Instant updatedAt
) {
    /** Nested read DTO for payment allocation lines. */
    public record AllocationDto(
            Long allocationId,
            Long invoiceId,
            String invoiceNumber,
            BigDecimal allocatedAmount,
            LocalDate allocationDate
    ) {}
}
