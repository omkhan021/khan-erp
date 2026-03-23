package com.khantrader.erp.ap.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Request DTO for creating a new supplier.
 */
public record CreateSupplierRequest(

        @NotBlank(message = "Supplier code is required")
        @Size(max = 20, message = "Supplier code must not exceed 20 characters")
        String supplierCode,

        @NotBlank(message = "Supplier name is required")
        @Size(max = 200, message = "Supplier name must not exceed 200 characters")
        String supplierName,

        @Size(max = 100) String contactPerson,
        @Size(max = 50)  String phone,
        @Email @Size(max = 200) String email,
        @Size(max = 200) String addressLine1,
        @Size(max = 200) String addressLine2,
        @Size(max = 100) String city,
        @Size(max = 100) String state,
        @Size(max = 100) String country,
        @Size(max = 50)  String ntnNo,
        @Size(max = 50)  String strNo,

        @Pattern(regexp = "NET15|NET30|NET45|NET60|IMMEDIATE",
                 message = "Payment terms must be one of: NET15, NET30, NET45, NET60, IMMEDIATE")
        String paymentTerms,

        @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
        String currencyCode,

        Long apControlAccountId,

        @DecimalMin(value = "0.00", message = "Credit limit must be non-negative")
        @Digits(integer = 16, fraction = 2)
        BigDecimal creditLimit,

        Boolean isWithholdingAgent,

        @Size(max = 1000) String notes
) {}
