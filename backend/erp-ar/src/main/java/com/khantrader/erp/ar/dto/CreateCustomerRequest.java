package com.khantrader.erp.ar.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

/**
 * Request payload for creating a new customer.
 */
public record CreateCustomerRequest(
        @NotBlank String customerCode,
        @NotBlank String customerName,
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
        Long arControlAccountId,
        BigDecimal creditLimit,
        Integer creditDays,
        String notes
) {}
