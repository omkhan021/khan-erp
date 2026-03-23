package com.khantrader.erp.ar.dto;

import com.khantrader.erp.ar.entity.ArInvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Full data transfer object for an AR invoice, including line details.
 */
public record ArInvoiceDto(
        Long invoiceId,
        String invoiceNumber,
        Long customerId,
        String customerName,
        String customerPoNo,
        LocalDate invoiceDate,
        LocalDate dueDate,
        String currencyCode,
        BigDecimal grossAmount,
        BigDecimal taxAmount,
        BigDecimal netAmount,
        BigDecimal receivedAmount,
        BigDecimal balanceAmount,
        ArInvoiceStatus status,
        String description,
        List<ArInvoiceLineDto> lines
) {}
