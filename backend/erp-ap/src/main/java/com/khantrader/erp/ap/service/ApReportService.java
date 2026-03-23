package com.khantrader.erp.ap.service;

import com.khantrader.erp.ap.dto.ApAgingRow;
import com.khantrader.erp.ap.dto.ApInvoiceDto;
import com.khantrader.erp.ap.dto.ApInvoiceSummaryDto;
import com.khantrader.erp.ap.dto.ApPaymentDto;
import com.khantrader.erp.ap.dto.SupplierDto;
import com.khantrader.erp.ap.entity.ApInvoiceEntity;
import com.khantrader.erp.ap.entity.ApPaymentEntity;
import com.khantrader.erp.ap.entity.ApPaymentStatus;
import com.khantrader.erp.ap.entity.SupplierEntity;
import com.khantrader.erp.ap.mapper.ApInvoiceMapper;
import com.khantrader.erp.ap.mapper.ApPaymentMapper;
import com.khantrader.erp.ap.mapper.SupplierMapper;
import com.khantrader.erp.ap.repository.ApInvoiceRepository;
import com.khantrader.erp.ap.repository.ApPaymentRepository;
import com.khantrader.erp.ap.repository.SupplierRepository;
import com.khantrader.erp.core.entity.CompanyEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for generating Accounts Payable reports.
 *
 * <p>Provides aging analysis, purchase register, input tax register, payment report,
 * and supplier balance list. All methods are read-only and do not modify data.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApReportService {

    private final ApInvoiceRepository invoiceRepository;
    private final ApPaymentRepository paymentRepository;
    private final SupplierRepository supplierRepository;
    private final ApInvoiceMapper invoiceMapper;
    private final ApPaymentMapper paymentMapper;
    private final SupplierMapper supplierMapper;
    private final EntityManager entityManager;

    /**
     * Generates the AP aging report grouped by supplier.
     *
     * <p>All POSTED and PARTIALLY_PAID invoices are retrieved and their outstanding
     * balances bucketed by days past due relative to {@link LocalDate#now()}:</p>
     * <ul>
     *   <li>Current: due date >= today (not yet overdue)</li>
     *   <li>1–30 days overdue</li>
     *   <li>31–60 days overdue</li>
     *   <li>61–90 days overdue</li>
     *   <li>91–120 days overdue</li>
     *   <li>120+ days overdue</li>
     * </ul>
     *
     * @param companyId the company scope
     * @return list of aging rows, one per supplier with outstanding balances
     */
    @Transactional(readOnly = true)
    public List<ApAgingRow> getAgingReport(Long companyId) {
        log.debug("Generating aging report for company={}", companyId);
        LocalDate today = LocalDate.now();
        List<ApInvoiceEntity> invoices = invoiceRepository.getAgingData(companyId);

        Map<Long, List<ApInvoiceEntity>> bySupplier = invoices.stream()
                .collect(Collectors.groupingBy(i -> i.getSupplier().getId()));

        List<ApAgingRow> rows = new ArrayList<>();
        for (Map.Entry<Long, List<ApInvoiceEntity>> entry : bySupplier.entrySet()) {
            SupplierEntity supplier = entry.getValue().get(0).getSupplier();

            BigDecimal current = BigDecimal.ZERO;
            BigDecimal d30 = BigDecimal.ZERO;
            BigDecimal d60 = BigDecimal.ZERO;
            BigDecimal d90 = BigDecimal.ZERO;
            BigDecimal d120 = BigDecimal.ZERO;
            BigDecimal d120plus = BigDecimal.ZERO;

            for (ApInvoiceEntity inv : entry.getValue()) {
                BigDecimal balance = inv.getBalanceAmount() != null ? inv.getBalanceAmount() : BigDecimal.ZERO;
                long daysOverdue = ChronoUnit.DAYS.between(inv.getDueDate(), today);

                if (daysOverdue <= 0) {
                    current = current.add(balance);
                } else if (daysOverdue <= 30) {
                    d30 = d30.add(balance);
                } else if (daysOverdue <= 60) {
                    d60 = d60.add(balance);
                } else if (daysOverdue <= 90) {
                    d90 = d90.add(balance);
                } else if (daysOverdue <= 120) {
                    d120 = d120.add(balance);
                } else {
                    d120plus = d120plus.add(balance);
                }
            }

            BigDecimal total = current.add(d30).add(d60).add(d90).add(d120).add(d120plus);
            rows.add(new ApAgingRow(
                    supplier.getId(),
                    supplier.getSupplierCode(),
                    supplier.getSupplierName(),
                    current, d30, d60, d90, d120, d120plus, total));
        }

        log.debug("Aging report generated: {} supplier rows", rows.size());
        return rows;
    }

    /**
     * Returns the purchase register — all POSTED invoices within the given date range,
     * ordered by invoice date.
     *
     * @param companyId the company scope
     * @param from      start of date range (inclusive)
     * @param to        end of date range (inclusive)
     * @return list of invoice summary DTOs
     */
    @Transactional(readOnly = true)
    public List<ApInvoiceSummaryDto> getPurchaseRegister(Long companyId, LocalDate from, LocalDate to) {
        log.debug("Generating purchase register for company={}, from={}, to={}", companyId, from, to);
        return invoiceRepository.findPostedByCompanyAndDateRange(companyId, from, to)
                .stream()
                .map(invoiceMapper::toSummaryDto)
                .collect(Collectors.toList());
    }

    /**
     * Returns the input tax register — all POSTED invoices with non-zero tax amounts
     * within the given date range.
     *
     * @param companyId the company scope
     * @param from      start of date range (inclusive)
     * @param to        end of date range (inclusive)
     * @return list of full invoice DTOs (including line-level tax details)
     */
    @Transactional(readOnly = true)
    public List<ApInvoiceDto> getInputTaxRegister(Long companyId, LocalDate from, LocalDate to) {
        log.debug("Generating input tax register for company={}, from={}, to={}", companyId, from, to);
        return invoiceRepository.findPostedByCompanyAndDateRange(companyId, from, to)
                .stream()
                .filter(inv -> inv.getTaxAmount() != null
                        && inv.getTaxAmount().compareTo(BigDecimal.ZERO) > 0)
                .map(invoiceMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Returns the payment report — all POSTED payments within the given date range.
     *
     * @param companyId the company scope
     * @param from      start of date range (inclusive)
     * @param to        end of date range (inclusive)
     * @return list of payment DTOs
     */
    @Transactional(readOnly = true)
    public List<ApPaymentDto> getPaymentReport(Long companyId, LocalDate from, LocalDate to) {
        log.debug("Generating payment report for company={}, from={}, to={}", companyId, from, to);
        return paymentRepository.findByCompanyAndDateRange(companyId, from, to)
                .stream()
                .filter(p -> p.getStatus() == ApPaymentStatus.POSTED)
                .map(paymentMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Returns the supplier balance list — all active suppliers for the company.
     *
     * <p>Each supplier's outstanding balance is the sum of balanceAmount across all
     * POSTED and PARTIALLY_PAID invoices. The balance is not stored on the supplier
     * entity itself; it is computed dynamically from the invoice data.</p>
     *
     * @param companyId the company scope
     * @return list of supplier DTOs for all active suppliers
     */
    @Transactional(readOnly = true)
    public List<SupplierDto> getSupplierBalanceList(Long companyId) {
        log.debug("Generating supplier balance list for company={}", companyId);
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        return supplierRepository.findByCompanyAndActive(company, true)
                .stream()
                .map(supplierMapper::toDto)
                .collect(Collectors.toList());
    }
}
