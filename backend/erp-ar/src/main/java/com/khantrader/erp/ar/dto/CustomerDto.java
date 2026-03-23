package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;

/**
 * Data transfer object representing a customer summary for API responses.
 */
public record CustomerDto(
        Long customerId,
        String customerCode,
        String customerName,
        String contactPerson,
        String phone,
        String email,
        String addressLine1,
        String city,
        String country,
        String paymentTerms,
        String currencyCode,
        BigDecimal creditLimit,
        Integer creditDays,
        BigDecimal avgDaysToPay,
        BigDecimal avgOutstanding,
        boolean active
) {}
