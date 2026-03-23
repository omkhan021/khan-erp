package com.khantrader.erp.ap.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Read DTO for a supplier record.
 */
public record SupplierDto(
        Long id,
        Long companyId,
        String supplierCode,
        String supplierName,
        String contactPerson,
        String phone,
        String email,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String country,
        String ntnNo,
        String strNo,
        String paymentTerms,
        String currencyCode,
        Long apControlAccountId,
        String apControlAccountCode,
        BigDecimal creditLimit,
        Boolean isWithholdingAgent,
        String notes,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {}
