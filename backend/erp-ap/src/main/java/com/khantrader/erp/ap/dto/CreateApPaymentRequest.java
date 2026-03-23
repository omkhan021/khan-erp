package com.khantrader.erp.ap.dto;

import com.khantrader.erp.ap.entity.ApPaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request DTO for creating a new AP vendor payment.
 */
public record CreateApPaymentRequest(

        @NotNull(message = "Supplier ID is required")
        Long supplierId,

        @NotNull(message = "Payment date is required")
        LocalDate paymentDate,

        @NotNull(message = "Fiscal period ID is required")
        Long fiscalPeriodId,

        @NotBlank(message = "Currency code is required")
        @Size(min = 3, max = 3)
        String currencyCode,

        @NotNull(message = "Exchange rate is required")
        @DecimalMin(value = "0.0000001", message = "Exchange rate must be positive")
        @Digits(integer = 12, fraction = 6)
        BigDecimal exchangeRate,

        @NotNull(message = "Payment amount is required")
        @DecimalMin(value = "0.01", message = "Payment amount must be positive")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount,

        @NotNull(message = "Payment method is required")
        ApPaymentMethod paymentMethod,

        @Size(max = 100) String bankName,
        @Size(max = 50)  String chequeNumber,
        LocalDate chequeDate,

        @Size(max = 500) String description,

        /** Bank/cash GL account to credit. */
        @NotNull(message = "Bank account ID is required")
        Long bankAccountId,

        @Valid
        List<PaymentAllocationRequest> allocations
) {}
