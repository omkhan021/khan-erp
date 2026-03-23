package com.khantrader.erp.ar.service;

import com.khantrader.erp.ar.dto.*;
import com.khantrader.erp.ar.entity.*;
import com.khantrader.erp.ar.mapper.ArInvoiceMapper;
import com.khantrader.erp.ar.repository.ArInvoiceRepository;
import com.khantrader.erp.ar.repository.CustomerRepository;
import com.khantrader.erp.core.dto.GlPostingRequest;
import com.khantrader.erp.core.dto.PageResponse;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.entity.FiscalPeriodEntity;
import com.khantrader.erp.core.exception.EntityNotFoundException;
import com.khantrader.erp.core.exception.ErpException;
import com.khantrader.erp.core.exception.ErrorCode;
import com.khantrader.erp.core.exception.ValidationException;
import com.khantrader.erp.core.service.GlPostingService;
import com.khantrader.erp.core.util.NumberSequenceGenerator;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for Accounts Receivable invoice management.
 *
 * <p>Handles the full invoice lifecycle: creation, approval workflow, GL posting,
 * and cancellation. When posting, credits revenue/tax accounts and debits the
 * customer's AR control account.</p>
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ArInvoiceService {

    private final ArInvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final ArInvoiceMapper invoiceMapper;
    private final GlPostingService glPostingService;
    private final NumberSequenceGenerator sequenceGenerator;
    private final EntityManager entityManager;

    @PreAuthorize("hasAuthority('AR_INVOICE_CREATE')")
    public ArInvoiceDto createInvoice(CreateArInvoiceRequest req, Long companyId) {
        log.info("Creating AR invoice for customer={}, company={}", req.customerId(), companyId);

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        CustomerEntity customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new EntityNotFoundException("Customer", req.customerId()));

        if (!customer.isActive()) {
            throw new ValidationException("customerId", "Customer is inactive");
        }

        FiscalPeriodEntity fiscalPeriod = entityManager.getReference(
                FiscalPeriodEntity.class, req.fiscalPeriodId());

        String invoiceNumber = sequenceGenerator.generate(
                "AR-INV", req.invoiceDate(), "ERP.SEQ_AR_INVOICES");

        ArInvoiceEntity invoice = ArInvoiceEntity.builder()
                .company(company)
                .customer(customer)
                .invoiceNumber(invoiceNumber)
                .customerPoNo(req.customerPoNo())
                .invoiceDate(req.invoiceDate())
                .dueDate(req.dueDate())
                .fiscalPeriod(fiscalPeriod)
                .currencyCode(req.currencyCode())
                .exchangeRate(req.exchangeRate() != null ? req.exchangeRate() : BigDecimal.ONE)
                .description(req.description())
                .salesOrderId(req.salesOrderId())
                .status(ArInvoiceStatus.DRAFT)
                .build();

        buildAndAttachLines(invoice, req.lines());
        calculateTotals(invoice);

        invoice = invoiceRepository.save(invoice);
        log.info("AR invoice created: id={}, number='{}'", invoice.getId(), invoice.getInvoiceNumber());
        return invoiceMapper.toDto(invoice);
    }

    @PreAuthorize("hasAuthority('AR_INVOICE_UPDATE')")
    public ArInvoiceDto updateInvoice(Long id, CreateArInvoiceRequest req) {
        log.info("Updating AR invoice id={}", id);
        ArInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ArInvoiceStatus.DRAFT) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Invoice can only be updated in DRAFT status");
        }

        CustomerEntity customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new EntityNotFoundException("Customer", req.customerId()));

        invoice.setCustomer(customer);
        invoice.setCustomerPoNo(req.customerPoNo());
        invoice.setInvoiceDate(req.invoiceDate());
        invoice.setDueDate(req.dueDate());
        invoice.setFiscalPeriod(entityManager.getReference(
                FiscalPeriodEntity.class, req.fiscalPeriodId()));
        invoice.setCurrencyCode(req.currencyCode());
        invoice.setExchangeRate(req.exchangeRate() != null ? req.exchangeRate() : BigDecimal.ONE);
        invoice.setDescription(req.description());
        invoice.setSalesOrderId(req.salesOrderId());

        invoice.getLines().clear();
        buildAndAttachLines(invoice, req.lines());
        calculateTotals(invoice);

        invoice = invoiceRepository.save(invoice);
        return invoiceMapper.toDto(invoice);
    }

    @PreAuthorize("hasAuthority('AR_INVOICE_SUBMIT')")
    public ArInvoiceDto submitInvoice(Long id) {
        log.info("Submitting AR invoice id={}", id);
        ArInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ArInvoiceStatus.DRAFT) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT invoices can be submitted");
        }

        invoice.setStatus(ArInvoiceStatus.SUBMITTED);
        invoice = invoiceRepository.save(invoice);
        log.info("AR invoice id={} submitted", id);
        return invoiceMapper.toDto(invoice);
    }

    @PreAuthorize("hasAuthority('AR_INVOICE_APPROVE')")
    public ArInvoiceDto approveInvoice(Long id) {
        log.info("Approving AR invoice id={}", id);
        ArInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ArInvoiceStatus.SUBMITTED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only SUBMITTED invoices can be approved");
        }

        String currentUser = getCurrentUsername();
        invoice.setStatus(ArInvoiceStatus.APPROVED);
        invoice.setApprovedBy(currentUser);
        invoice.setApprovedAt(Instant.now());

        invoice = invoiceRepository.save(invoice);
        log.info("AR invoice id={} approved by '{}'", id, currentUser);
        return invoiceMapper.toDto(invoice);
    }

    @PreAuthorize("hasAuthority('AR_INVOICE_POST')")
    public ArInvoiceDto postInvoice(Long id) {
        log.info("Posting AR invoice id={}", id);
        ArInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ArInvoiceStatus.APPROVED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only APPROVED invoices can be posted");
        }

        if (invoice.getCustomer().getArControlAccount() == null) {
            throw new ValidationException("customer.arControlAccount",
                    "Customer does not have an AR control account configured");
        }

        List<GlPostingRequest.GlPostingLine> glLines = new ArrayList<>();

        // Debit: AR control account for the full net amount (customer owes us)
        glLines.add(new GlPostingRequest.GlPostingLine(
                invoice.getCustomer().getArControlAccount().getId(),
                invoice.getNetAmount(), BigDecimal.ZERO,
                "AR: " + invoice.getInvoiceNumber() + " - " + invoice.getCustomer().getCustomerName(),
                null, null
        ));

        // Credit: each line's revenue GL account for the line amount (excluding tax)
        for (ArInvoiceLineEntity line : invoice.getLines()) {
            if (line.getGlAccount() == null) {
                throw new ValidationException("glAccount",
                        "Line " + line.getLineNumber() + " is missing a GL account");
            }
            BigDecimal lineExclTax = line.getLineTotal().subtract(line.getTaxAmount());
            if (lineExclTax.compareTo(BigDecimal.ZERO) > 0) {
                glLines.add(new GlPostingRequest.GlPostingLine(
                        line.getGlAccount().getId(),
                        BigDecimal.ZERO, lineExclTax,
                        "Revenue: " + line.getDescription(),
                        line.getCostCenter(), line.getDepartment()
                ));
            }
            // Credit: output tax account for the tax portion
            if (line.getTaxAmount() != null && line.getTaxAmount().compareTo(BigDecimal.ZERO) > 0) {
                // Use the line GL account as a proxy for the output tax account.
                // In production a dedicated output tax GL account lookup would be applied here.
                glLines.add(new GlPostingRequest.GlPostingLine(
                        line.getGlAccount().getId(),
                        BigDecimal.ZERO, line.getTaxAmount(),
                        "Output Tax: " + line.getTaxCode(),
                        null, null
                ));
            }
        }

        GlPostingRequest glRequest = new GlPostingRequest(
                invoice.getCompany().getId(),
                invoice.getFiscalPeriod().getId(),
                "AR",
                "CUSTOMER_INVOICE",
                invoice.getId(),
                "Customer Invoice: " + invoice.getInvoiceNumber() + " - "
                        + invoice.getCustomer().getCustomerName(),
                invoice.getCurrencyCode(),
                invoice.getExchangeRate(),
                invoice.getInvoiceDate(),
                glLines
        );

        Long journalId = glPostingService.postToGl(glRequest);
        GlJournalEntity journal = entityManager.getReference(GlJournalEntity.class, journalId);

        String currentUser = getCurrentUsername();
        invoice.setGlJournal(journal);
        invoice.setStatus(ArInvoiceStatus.POSTED);
        invoice.setReceivedAmount(BigDecimal.ZERO);
        invoice.setBalanceAmount(invoice.getNetAmount());
        invoice.setPostedBy(currentUser);
        invoice.setPostedAt(Instant.now());

        invoice = invoiceRepository.save(invoice);
        log.info("AR invoice id={} posted to GL, journal id={}", id, journalId);
        return invoiceMapper.toDto(invoice);
    }

    @PreAuthorize("hasAuthority('AR_INVOICE_CANCEL')")
    public ArInvoiceDto cancelInvoice(Long id) {
        log.info("Cancelling AR invoice id={}", id);
        ArInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ArInvoiceStatus.DRAFT
                && invoice.getStatus() != ArInvoiceStatus.SUBMITTED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT or SUBMITTED invoices can be cancelled");
        }

        invoice.setStatus(ArInvoiceStatus.CANCELLED);
        invoice = invoiceRepository.save(invoice);
        log.info("AR invoice id={} cancelled", id);
        return invoiceMapper.toDto(invoice);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_INVOICE_VIEW')")
    public ArInvoiceDto getInvoice(Long id) {
        return invoiceMapper.toDto(findInvoiceById(id));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_INVOICE_VIEW')")
    public PageResponse<ArInvoiceSummaryDto> getInvoices(Long companyId, ArInvoiceStatus status,
                                                          Long customerId, Pageable pageable) {
        Page<ArInvoiceSummaryDto> page;

        if (status != null && customerId != null) {
            page = invoiceRepository
                    .findByCompanyIdAndCustomerId(companyId, customerId, pageable)
                    .map(invoiceMapper::toSummaryDto);
        } else if (status != null) {
            page = invoiceRepository
                    .findByCompanyIdAndStatus(companyId, status, pageable)
                    .map(invoiceMapper::toSummaryDto);
        } else if (customerId != null) {
            page = invoiceRepository
                    .findByCompanyIdAndCustomerId(companyId, customerId, pageable)
                    .map(invoiceMapper::toSummaryDto);
        } else {
            page = invoiceRepository
                    .findByCompanyIdAndStatus(companyId, ArInvoiceStatus.POSTED, pageable)
                    .map(invoiceMapper::toSummaryDto);
        }

        return PageResponse.of(page);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_INVOICE_VIEW')")
    public List<ArAgingRow> getAgingReport(Long companyId) {
        LocalDate today = LocalDate.now();
        List<ArInvoiceEntity> invoices = invoiceRepository.findOutstandingInvoices(companyId);

        Map<Long, List<ArInvoiceEntity>> byCustomer = invoices.stream()
                .collect(Collectors.groupingBy(i -> i.getCustomer().getId()));

        List<ArAgingRow> rows = new ArrayList<>();
        for (Map.Entry<Long, List<ArInvoiceEntity>> entry : byCustomer.entrySet()) {
            CustomerEntity customer = entry.getValue().get(0).getCustomer();
            BigDecimal current = BigDecimal.ZERO;
            BigDecimal d30 = BigDecimal.ZERO;
            BigDecimal d60 = BigDecimal.ZERO;
            BigDecimal d90 = BigDecimal.ZERO;
            BigDecimal d120plus = BigDecimal.ZERO;

            for (ArInvoiceEntity inv : entry.getValue()) {
                BigDecimal balance = inv.getBalanceAmount();
                long daysOverdue = ChronoUnit.DAYS.between(inv.getDueDate(), today);

                if (daysOverdue <= 0) {
                    current = current.add(balance);
                } else if (daysOverdue <= 30) {
                    d30 = d30.add(balance);
                } else if (daysOverdue <= 60) {
                    d60 = d60.add(balance);
                } else if (daysOverdue <= 90) {
                    d90 = d90.add(balance);
                } else {
                    d120plus = d120plus.add(balance);
                }
            }

            BigDecimal total = current.add(d30).add(d60).add(d90).add(d120plus);
            rows.add(new ArAgingRow(
                    customer.getId(), customer.getCustomerCode(), customer.getCustomerName(),
                    current, d30, d60, d90, d120plus, total, customer.getCreditLimit()));
        }

        return rows;
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private void buildAndAttachLines(ArInvoiceEntity invoice, List<ArInvoiceLineRequest> lineRequests) {
        int lineNumber = 1;
        for (ArInvoiceLineRequest req : lineRequests) {
            ArInvoiceLineEntity line = ArInvoiceLineEntity.builder()
                    .invoice(invoice)
                    .lineNumber(lineNumber++)
                    .itemCode(req.itemCode())
                    .description(req.description())
                    .quantity(req.quantity())
                    .unitPrice(req.unitPrice())
                    .discountPct(req.discountPct() != null ? req.discountPct() : BigDecimal.ZERO)
                    .taxCode(req.taxCode())
                    .taxRate(req.taxRate() != null ? req.taxRate() : BigDecimal.ZERO)
                    .costCenter(req.costCenter())
                    .department(req.department())
                    .build();

            if (req.glAccountId() != null) {
                line.setGlAccount(entityManager.getReference(GlAccountEntity.class, req.glAccountId()));
            }

            // Calculate line amounts
            BigDecimal gross = req.quantity().multiply(req.unitPrice()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal discountAmt = BigDecimal.ZERO;
            if (req.discountPct() != null && req.discountPct().compareTo(BigDecimal.ZERO) > 0) {
                discountAmt = gross.multiply(req.discountPct())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            }
            BigDecimal afterDiscount = gross.subtract(discountAmt);
            BigDecimal taxAmt = BigDecimal.ZERO;
            if (req.taxRate() != null && req.taxRate().compareTo(BigDecimal.ZERO) > 0) {
                taxAmt = afterDiscount.multiply(req.taxRate())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            }
            line.setTaxAmount(taxAmt);
            line.setLineTotal(afterDiscount.add(taxAmt));

            invoice.getLines().add(line);
        }
    }

    private void calculateTotals(ArInvoiceEntity invoice) {
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;

        for (ArInvoiceLineEntity line : invoice.getLines()) {
            BigDecimal lineGross = line.getQuantity().multiply(line.getUnitPrice())
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineDiscount = lineGross.multiply(line.getDiscountPct())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            gross = gross.add(lineGross);
            discount = discount.add(lineDiscount);
            tax = tax.add(line.getTaxAmount());
        }

        invoice.setGrossAmount(gross);
        invoice.setDiscountAmount(discount);
        invoice.setTaxAmount(tax);
        // netAmount = grossAmount - discountAmount + taxAmount
        invoice.setNetAmount(gross.subtract(discount).add(tax));
        invoice.setReceivedAmount(BigDecimal.ZERO);
        invoice.setBalanceAmount(invoice.getNetAmount());
    }

    private ArInvoiceEntity findInvoiceById(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ArInvoice", id));
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}
