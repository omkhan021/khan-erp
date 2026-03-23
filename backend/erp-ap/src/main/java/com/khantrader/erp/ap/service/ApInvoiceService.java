package com.khantrader.erp.ap.service;

import com.khantrader.erp.ap.dto.*;
import com.khantrader.erp.ap.entity.*;
import com.khantrader.erp.ap.mapper.ApInvoiceMapper;
import com.khantrader.erp.ap.repository.ApInvoiceRepository;
import com.khantrader.erp.ap.repository.SupplierRepository;
import com.khantrader.erp.core.dto.GlPostingRequest;
import com.khantrader.erp.core.dto.PageResponse;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.entity.FiscalPeriodEntity;
import com.khantrader.erp.core.exception.EntityNotFoundException;
import com.khantrader.erp.core.exception.ErpException;
import com.khantrader.erp.core.exception.ErrorCode;
import com.khantrader.erp.core.exception.ValidationException;
import com.khantrader.erp.core.service.GlPostingService;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for Accounts Payable invoice management.
 *
 * <p>Handles the full invoice lifecycle: creation, approval workflow, GL posting,
 * and cancellation. When posting, debits expense/tax accounts and credits the supplier's
 * AP control account.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApInvoiceService {

    private final ApInvoiceRepository invoiceRepository;
    private final SupplierRepository supplierRepository;
    private final ApInvoiceMapper invoiceMapper;
    private final GlPostingService glPostingService;
    private final EntityManager entityManager;

    @Transactional
    @PreAuthorize("hasAuthority('AP_INVOICE_CREATE')")
    public ApInvoiceDto createInvoice(CreateApInvoiceRequest request, Long companyId) {
        log.info("Creating AP invoice '{}' for company={}", request.invoiceNumber(), companyId);

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        SupplierEntity supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new EntityNotFoundException("Supplier", request.supplierId()));

        if (!supplier.isActive()) {
            throw new ValidationException("supplierCode", "Supplier is inactive");
        }

        FiscalPeriodEntity fiscalPeriod = entityManager.getReference(
                FiscalPeriodEntity.class, request.fiscalPeriodId());

        ApInvoiceEntity invoice = ApInvoiceEntity.builder()
                .company(company)
                .supplier(supplier)
                .invoiceNumber(request.invoiceNumber())
                .supplierInvoiceNo(request.supplierInvoiceNo())
                .invoiceDate(request.invoiceDate())
                .dueDate(request.dueDate())
                .fiscalPeriod(fiscalPeriod)
                .currencyCode(request.currencyCode())
                .exchangeRate(request.exchangeRate())
                .description(request.description())
                .poRef(request.poRef())
                .status(ApInvoiceStatus.DRAFT)
                .build();

        buildAndAttachLines(invoice, request.lines());
        calculateTotals(invoice);

        invoice = invoiceRepository.save(invoice);
        log.info("AP invoice created: id={}, number='{}'", invoice.getId(), invoice.getInvoiceNumber());
        return invoiceMapper.toDto(invoice);
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_INVOICE_UPDATE')")
    public ApInvoiceDto updateInvoice(Long id, CreateApInvoiceRequest request) {
        log.info("Updating AP invoice id={}", id);
        ApInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ApInvoiceStatus.DRAFT) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Invoice can only be updated in DRAFT status");
        }

        SupplierEntity supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new EntityNotFoundException("Supplier", request.supplierId()));

        invoice.setSupplier(supplier);
        invoice.setInvoiceNumber(request.invoiceNumber());
        invoice.setSupplierInvoiceNo(request.supplierInvoiceNo());
        invoice.setInvoiceDate(request.invoiceDate());
        invoice.setDueDate(request.dueDate());
        invoice.setFiscalPeriod(entityManager.getReference(FiscalPeriodEntity.class, request.fiscalPeriodId()));
        invoice.setCurrencyCode(request.currencyCode());
        invoice.setExchangeRate(request.exchangeRate());
        invoice.setDescription(request.description());
        invoice.setPoRef(request.poRef());

        invoice.getLines().clear();
        buildAndAttachLines(invoice, request.lines());
        calculateTotals(invoice);

        invoice = invoiceRepository.save(invoice);
        return invoiceMapper.toDto(invoice);
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_INVOICE_SUBMIT')")
    public ApInvoiceDto submitInvoice(Long id) {
        log.info("Submitting AP invoice id={}", id);
        ApInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ApInvoiceStatus.DRAFT) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT invoices can be submitted");
        }

        invoice.setStatus(ApInvoiceStatus.SUBMITTED);
        invoice = invoiceRepository.save(invoice);
        log.info("AP invoice id={} submitted", id);
        return invoiceMapper.toDto(invoice);
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_INVOICE_APPROVE')")
    public ApInvoiceDto approveInvoice(Long id) {
        log.info("Approving AP invoice id={}", id);
        ApInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ApInvoiceStatus.SUBMITTED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only SUBMITTED invoices can be approved");
        }

        String currentUser = getCurrentUsername();
        invoice.setStatus(ApInvoiceStatus.APPROVED);
        invoice.setApprovedBy(currentUser);
        invoice.setApprovedAt(Instant.now());

        invoice = invoiceRepository.save(invoice);
        log.info("AP invoice id={} approved by '{}'", id, currentUser);
        return invoiceMapper.toDto(invoice);
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_INVOICE_POST')")
    public ApInvoiceDto postInvoice(Long id) {
        log.info("Posting AP invoice id={}", id);
        ApInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ApInvoiceStatus.APPROVED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only APPROVED invoices can be posted");
        }

        if (invoice.getSupplier().getApControlAccount() == null) {
            throw new ValidationException("supplier.apControlAccount",
                    "Supplier does not have an AP control account configured");
        }

        // Build GL posting: Debit expense lines, Credit AP control account
        List<GlPostingRequest.GlPostingLine> glLines = new ArrayList<>();

        for (ApInvoiceLineEntity line : invoice.getLines()) {
            if (line.getGlAccount() == null) {
                throw new ValidationException("glAccount",
                        "Line " + line.getLineNumber() + " is missing a GL account");
            }
            // Debit expense account for line total (excluding tax)
            BigDecimal lineExclTax = line.getLineTotal().subtract(line.getTaxAmount());
            if (lineExclTax.compareTo(BigDecimal.ZERO) > 0) {
                glLines.add(new GlPostingRequest.GlPostingLine(
                        line.getGlAccount().getId(),
                        lineExclTax, BigDecimal.ZERO,
                        "Expense: " + line.getDescription(),
                        line.getCostCenter(), line.getDepartment()
                ));
            }
            // Debit tax account if applicable
            if (line.getTaxAmount() != null && line.getTaxAmount().compareTo(BigDecimal.ZERO) > 0) {
                // Use a dedicated input tax GL account; for simplicity, using the same expense account
                // In production, a tax account lookup would be done here
                glLines.add(new GlPostingRequest.GlPostingLine(
                        line.getGlAccount().getId(),
                        line.getTaxAmount(), BigDecimal.ZERO,
                        "Input Tax: " + line.getTaxCode(),
                        null, null
                ));
            }
        }

        // Credit AP control account for the full net amount
        glLines.add(new GlPostingRequest.GlPostingLine(
                invoice.getSupplier().getApControlAccount().getId(),
                BigDecimal.ZERO, invoice.getNetAmount(),
                "AP: " + invoice.getInvoiceNumber(),
                null, null
        ));

        GlPostingRequest glRequest = new GlPostingRequest(
                invoice.getCompany().getId(),
                invoice.getFiscalPeriod().getId(),
                "AP",
                "VENDOR_INVOICE",
                invoice.getId(),
                "Vendor Invoice: " + invoice.getInvoiceNumber() + " - " + invoice.getSupplier().getSupplierName(),
                invoice.getCurrencyCode(),
                invoice.getExchangeRate(),
                invoice.getInvoiceDate(),
                glLines
        );

        Long journalId = glPostingService.postToGl(glRequest);
        GlJournalEntity journal = entityManager.getReference(GlJournalEntity.class, journalId);

        String currentUser = getCurrentUsername();
        invoice.setGlJournal(journal);
        invoice.setStatus(ApInvoiceStatus.POSTED);
        invoice.setPaidAmount(BigDecimal.ZERO);
        invoice.setBalanceAmount(invoice.getNetAmount());
        invoice.setPostedBy(currentUser);
        invoice.setPostedAt(Instant.now());

        invoice = invoiceRepository.save(invoice);
        log.info("AP invoice id={} posted to GL, journal id={}", id, journalId);
        return invoiceMapper.toDto(invoice);
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_INVOICE_CANCEL')")
    public ApInvoiceDto cancelInvoice(Long id, String reason) {
        log.info("Cancelling AP invoice id={}", id);
        ApInvoiceEntity invoice = findInvoiceById(id);

        if (invoice.getStatus() != ApInvoiceStatus.DRAFT
                && invoice.getStatus() != ApInvoiceStatus.SUBMITTED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT or SUBMITTED invoices can be cancelled");
        }

        invoice.setStatus(ApInvoiceStatus.CANCELLED);
        invoice.setDescription((invoice.getDescription() != null ? invoice.getDescription() + " | " : "")
                + "Cancelled: " + reason);
        invoice = invoiceRepository.save(invoice);
        log.info("AP invoice id={} cancelled", id);
        return invoiceMapper.toDto(invoice);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AP_INVOICE_VIEW')")
    public ApInvoiceDto getInvoice(Long id) {
        return invoiceMapper.toDto(findInvoiceById(id));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AP_INVOICE_VIEW')")
    public PageResponse<ApInvoiceSummaryDto> getInvoices(Long companyId, ApInvoiceStatus status,
                                                          Long supplierId, Pageable pageable) {
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        Page<ApInvoiceSummaryDto> page;

        if (status != null && supplierId != null) {
            SupplierEntity supplier = entityManager.getReference(SupplierEntity.class, supplierId);
            page = invoiceRepository.findByCompanyAndSupplier(company, supplier, pageable)
                    .map(invoiceMapper::toSummaryDto);
        } else if (status != null) {
            page = invoiceRepository.findByCompanyAndStatus(company, status, pageable)
                    .map(invoiceMapper::toSummaryDto);
        } else if (supplierId != null) {
            SupplierEntity supplier = entityManager.getReference(SupplierEntity.class, supplierId);
            page = invoiceRepository.findByCompanyAndSupplier(company, supplier, pageable)
                    .map(invoiceMapper::toSummaryDto);
        } else {
            page = invoiceRepository.findByCompany(company, pageable)
                    .map(invoiceMapper::toSummaryDto);
        }

        return PageResponse.of(page);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AP_INVOICE_VIEW')")
    public List<ApAgingRow> getAgingReport(Long companyId) {
        LocalDate today = LocalDate.now();
        List<ApInvoiceEntity> invoices = invoiceRepository.getAgingData(companyId);

        // Group by supplier
        Map<Long, List<ApInvoiceEntity>> bySupplier = invoices.stream()
                .collect(Collectors.groupingBy(i -> i.getSupplier().getId()));

        List<ApAgingRow> rows = new ArrayList<>();
        for (Map.Entry<Long, List<ApInvoiceEntity>> entry : bySupplier.entrySet()) {
            SupplierEntity supplier = entry.getValue().get(0).getSupplier();
            BigDecimal current = BigDecimal.ZERO, d30 = BigDecimal.ZERO, d60 = BigDecimal.ZERO;
            BigDecimal d90 = BigDecimal.ZERO, d120 = BigDecimal.ZERO, d120plus = BigDecimal.ZERO;

            for (ApInvoiceEntity inv : entry.getValue()) {
                BigDecimal balance = inv.getBalanceAmount();
                long daysOverdue = ChronoUnit.DAYS.between(inv.getDueDate(), today);

                if (daysOverdue <= 0) current = current.add(balance);
                else if (daysOverdue <= 30) d30 = d30.add(balance);
                else if (daysOverdue <= 60) d60 = d60.add(balance);
                else if (daysOverdue <= 90) d90 = d90.add(balance);
                else if (daysOverdue <= 120) d120 = d120.add(balance);
                else d120plus = d120plus.add(balance);
            }

            BigDecimal total = current.add(d30).add(d60).add(d90).add(d120).add(d120plus);
            rows.add(new ApAgingRow(
                    supplier.getId(), supplier.getSupplierCode(), supplier.getSupplierName(),
                    current, d30, d60, d90, d120, d120plus, total));
        }

        return rows;
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private void buildAndAttachLines(ApInvoiceEntity invoice, List<InvoiceLineRequest> lineRequests) {
        int lineNumber = 1;
        for (InvoiceLineRequest req : lineRequests) {
            ApInvoiceLineEntity line = ApInvoiceLineEntity.builder()
                    .invoice(invoice)
                    .lineNumber(lineNumber++)
                    .description(req.description())
                    .quantity(req.quantity())
                    .unitPrice(req.unitPrice())
                    .discountPct(req.discountPct() != null ? req.discountPct() : BigDecimal.ZERO)
                    .taxCode(req.taxCode())
                    .taxRate(req.taxRate() != null ? req.taxRate() : BigDecimal.ZERO)
                    .costCenter(req.costCenter())
                    .department(req.department())
                    .projectCode(req.projectCode())
                    .poLineRef(req.poLineRef())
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

    private void calculateTotals(ApInvoiceEntity invoice) {
        BigDecimal gross = BigDecimal.ZERO, tax = BigDecimal.ZERO, discount = BigDecimal.ZERO;
        for (ApInvoiceLineEntity line : invoice.getLines()) {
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
        invoice.setNetAmount(gross.subtract(discount).add(tax));
        invoice.setBalanceAmount(invoice.getNetAmount());
    }

    private ApInvoiceEntity findInvoiceById(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ApInvoice", id));
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}
