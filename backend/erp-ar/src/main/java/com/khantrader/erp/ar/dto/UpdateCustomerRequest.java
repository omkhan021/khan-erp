package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;

/**
 * Request payload for updating an existing customer's mutable fields.
 */
public record UpdateCustomerRequest(
        String customerName,
        String contactPerson,
        String phone,
        String email,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String country,
        String paymentTerms,
        BigDecimal creditLimit,
        Integer creditDays,
        String notes
) {}
