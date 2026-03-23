package com.khantrader.erp.ar.service;

import com.khantrader.erp.ar.dto.*;
import com.khantrader.erp.ar.entity.ArInvoiceEntity;
import com.khantrader.erp.ar.entity.ArInvoiceStatus;
import com.khantrader.erp.ar.repository.ArInvoiceRepository;
import com.khantrader.erp.ar.repository.ArReceiptRepository;
import com.khantrader.erp.ar.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service providing various AR analytical and compliance reports.
 *
 * <p>Reports include AR aging, customer statements, output tax register,
 * sales register, cash projection, average collection period, and outstanding invoice lists.</p>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ArReportService {

    private final ArInvoiceService invoiceService;
    private final CustomerService customerService;
    private final DunningService dunningService;
    private final ArInvoiceRepository invoiceRepository;
    private final ArReceiptRepository receiptRepository;
    private final CustomerRepository customerRepository;

    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public List<ArAgingRow> getAgingReport(Long companyId) {
        return invoiceService.getAgingReport(companyId);
    }

    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public CustomerStatementDto getCustomerStatement(Long customerId, LocalDate from, LocalDate to) {
        return customerService.getCustomerStatement(customerId, from, to);
    }

    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public List<Map<String, Object>> getOutputTaxRegister(Long companyId, LocalDate from,
                                                           LocalDate to) {
        List<ArInvoiceEntity> invoices =
                invoiceRepository.findPostedByCompanyAndDateRange(companyId, from, to);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ArInvoiceEntity inv : invoices) {
            inv.getLines().forEach(line -> {
                if (line.getTaxAmount() != null
                        && line.getTaxAmount().compareTo(BigDecimal.ZERO) > 0) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("invoiceNumber", inv.getInvoiceNumber());
                    row.put("invoiceDate", inv.getInvoiceDate());
                    row.put("customerName", inv.getCustomer().getCustomerName());
                    row.put("customerNtn", inv.getCustomer().getNtnNo());
                    row.put("taxCode", line.getTaxCode());
                    row.put("taxRate", line.getTaxRate());
                    row.put("taxableAmount",
                            line.getLineTotal().subtract(line.getTaxAmount()));
                    row.put("taxAmount", line.getTaxAmount());
                    rows.add(row);
                }
            });
        }
        return rows;
    }

    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public List<Map<String, Object>> getSalesRegister(Long companyId, LocalDate from,
                                                       LocalDate to) {
        List<ArInvoiceEntity> invoices =
                invoiceRepository.findPostedByCompanyAndDateRange(companyId, from, to);

        return invoices.stream().map(inv -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("invoiceNumber", inv.getInvoiceNumber());
            row.put("invoiceDate", inv.getInvoiceDate());
            row.put("dueDate", inv.getDueDate());
            row.put("customerId", inv.getCustomer().getId());
            row.put("customerName", inv.getCustomer().getCustomerName());
            row.put("currencyCode", inv.getCurrencyCode());
            row.put("grossAmount", inv.getGrossAmount());
            row.put("discountAmount", inv.getDiscountAmount());
            row.put("taxAmount", inv.getTaxAmount());
            row.put("netAmount", inv.getNetAmount());
            row.put("receivedAmount", inv.getReceivedAmount());
            row.put("balanceAmount", inv.getBalanceAmount());
            row.put("status", inv.getStatus().name());
            return row;
        }).collect(Collectors.toList());
    }

    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public List<CashProjectionRow> getCashProjection(Long companyId, LocalDate from, LocalDate to) {
        return dunningService.getCashProjection(companyId, from, to);
    }

    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public Map<String, Object> getAverageCollectionPeriod(Long companyId) {
        LocalDate today = LocalDate.now();
        LocalDate yearStart = today.withDayOfYear(1);

        List<ArInvoiceEntity> postedInvoices =
                invoiceRepository.findPostedByCompanyAndDateRange(companyId, yearStart, today);

        BigDecimal totalRevenue = postedInvoices.stream()
                .map(ArInvoiceEntity::getNetAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Total AR balance currently outstanding
        BigDecimal totalOutstanding = invoiceRepository.findOutstandingInvoices(companyId)
                .stream()
                .map(ArInvoiceEntity::getBalanceAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long daysPeriod = ChronoUnit.DAYS.between(yearStart, today);
        if (daysPeriod <= 0) daysPeriod = 1;

        // DSO = (AR Balance / Revenue) * Days
        BigDecimal dso = BigDecimal.ZERO;
        if (totalRevenue.compareTo(BigDecimal.ZERO) > 0) {
            dso = totalOutstanding
                    .multiply(BigDecimal.valueOf(daysPeriod))
                    .divide(totalRevenue, 2, RoundingMode.HALF_UP);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("companyId", companyId);
        result.put("periodStart", yearStart);
        result.put("periodEnd", today);
        result.put("totalRevenue", totalRevenue);
        result.put("totalOutstanding", totalOutstanding);
        result.put("daysSalesOutstanding", dso);
        return result;
    }

    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public List<ArInvoiceSummaryDto> getOutstandingInvoices(Long companyId, Long customerId) {
        List<ArInvoiceEntity> invoices;

        if (customerId != null) {
            invoices = invoiceRepository.findOpenInvoicesByCustomer(customerId);
        } else {
            invoices = invoiceRepository.findOutstandingInvoices(companyId);
        }

        return invoices.stream().map(inv -> new ArInvoiceSummaryDto(
                inv.getId(),
                inv.getInvoiceNumber(),
                inv.getCustomer().getCustomerName(),
                inv.getInvoiceDate(),
                inv.getDueDate(),
                inv.getNetAmount(),
                inv.getBalanceAmount(),
                inv.getStatus()
        )).collect(Collectors.toList());
    }
}
