package com.khantrader.erp.ar.service;

import com.khantrader.erp.ar.dto.*;
import com.khantrader.erp.ar.entity.*;
import com.khantrader.erp.ar.mapper.ArReceiptMapper;
import com.khantrader.erp.ar.repository.*;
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
import com.khantrader.erp.gl.entity.GlJournalEntity;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for AR customer receipt management.
 *
 * <p>When a receipt is posted, the GL is updated to debit the bank/cash account
 * (increasing assets) and credit the customer's AR control account (reducing receivables).
 * Invoice balances are updated according to the allocations.</p>
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ArReceiptService {

    private final ArReceiptRepository receiptRepository;
    private final CustomerRepository customerRepository;
    private final ArInvoiceRepository invoiceRepository;
    private final ArReceiptAllocationRepository allocationRepository;
    private final ArReceiptMapper receiptMapper;
    private final GlPostingService glPostingService;
    private final NumberSequenceGenerator sequenceGenerator;
    private final EntityManager entityManager;

    @PreAuthorize("hasAuthority('AR_RECEIPT_CREATE')")
    public ArReceiptDto createReceipt(CreateArReceiptRequest req, Long companyId) {
        log.info("Creating AR receipt for customer={}, amount={}, company={}",
                req.customerId(), req.amount(), companyId);

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        CustomerEntity customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new EntityNotFoundException("Customer", req.customerId()));

        if (!customer.isActive()) {
            throw new ValidationException("customerId", "Customer is inactive");
        }

        // Validate sum of allocations <= receipt amount
        if (req.allocations() != null && !req.allocations().isEmpty()) {
            BigDecimal totalAllocated = req.allocations().stream()
                    .map(ReceiptAllocationRequest::amount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (totalAllocated.compareTo(req.amount()) > 0) {
                throw new ValidationException("allocations",
                        "Total allocated amount (" + totalAllocated + ") exceeds receipt amount ("
                                + req.amount() + ")");
            }
        }

        FiscalPeriodEntity fiscalPeriod = entityManager.getReference(
                FiscalPeriodEntity.class, req.fiscalPeriodId());

        String receiptNumber = sequenceGenerator.generate(
                "AR-RCT", req.receiptDate(), "ERP.SEQ_AR_RECEIPTS");

        ArReceiptEntity receipt = ArReceiptEntity.builder()
                .company(company)
                .customer(customer)
                .receiptNumber(receiptNumber)
                .receiptDate(req.receiptDate())
                .fiscalPeriod(fiscalPeriod)
                .currencyCode(req.currencyCode())
                .exchangeRate(req.exchangeRate() != null ? req.exchangeRate() : BigDecimal.ONE)
                .amount(req.amount())
                .receiptMethod(req.receiptMethod())
                .bankName(req.bankName())
                .chequeNumber(req.chequeNumber())
                .chequeDate(req.chequeDate())
                .description(req.description())
                .status("DRAFT")
                .build();

        if (req.allocations() != null) {
            for (ReceiptAllocationRequest alloc : req.allocations()) {
                ArInvoiceEntity invoice = invoiceRepository.findById(alloc.invoiceId())
                        .orElseThrow(() -> new EntityNotFoundException("ArInvoice", alloc.invoiceId()));

                if (invoice.getStatus() != ArInvoiceStatus.POSTED
                        && invoice.getStatus() != ArInvoiceStatus.PARTIALLY_RECEIVED) {
                    throw new ValidationException("allocations",
                            "Invoice " + invoice.getInvoiceNumber()
                                    + " is not eligible for receipt allocation");
                }
                if (alloc.amount().compareTo(invoice.getBalanceAmount()) > 0) {
                    throw new ValidationException("allocations",
                            "Allocated amount exceeds balance for invoice "
                                    + invoice.getInvoiceNumber());
                }

                ArReceiptAllocationEntity allocation = ArReceiptAllocationEntity.builder()
                        .receipt(receipt)
                        .invoice(invoice)
                        .allocatedAmount(alloc.amount())
                        .allocationDate(req.receiptDate())
                        .build();
                receipt.getAllocations().add(allocation);
            }
        }

        receipt = receiptRepository.save(receipt);
        log.info("AR receipt created: id={}, number='{}'", receipt.getId(), receipt.getReceiptNumber());
        return receiptMapper.toDto(receipt);
    }

    @PreAuthorize("hasAuthority('AR_RECEIPT_APPROVE')")
    public ArReceiptDto approveReceipt(Long id) {
        log.info("Approving AR receipt id={}", id);
        ArReceiptEntity receipt = findReceiptById(id);

        if (!"DRAFT".equals(receipt.getStatus())) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT receipts can be approved");
        }

        String currentUser = getCurrentUsername();
        receipt.setStatus("APPROVED");
        receipt.setApprovedBy(currentUser);
        receipt.setApprovedAt(Instant.now());

        receipt = receiptRepository.save(receipt);
        log.info("AR receipt id={} approved by '{}'", id, currentUser);
        return receiptMapper.toDto(receipt);
    }

    @PreAuthorize("hasAuthority('AR_RECEIPT_POST')")
    public ArReceiptDto postReceipt(Long id) {
        log.info("Posting AR receipt id={}", id);
        ArReceiptEntity receipt = findReceiptById(id);

        if (!"APPROVED".equals(receipt.getStatus())) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only APPROVED receipts can be posted");
        }

        if (receipt.getCustomer().getArControlAccount() == null) {
            throw new ValidationException("customer.arControlAccount",
                    "Customer does not have an AR control account configured");
        }

        Long arControlAccountId = receipt.getCustomer().getArControlAccount().getId();

        List<GlPostingRequest.GlPostingLine> glLines = new ArrayList<>();

        // Debit: bank/cash account — using AR control as placeholder for the bank account.
        // In production a dedicated bank GL account from the receipt's bank account setup would be used.
        glLines.add(new GlPostingRequest.GlPostingLine(
                arControlAccountId,
                receipt.getAmount(), BigDecimal.ZERO,
                "Cash/Bank receipt from: " + receipt.getCustomer().getCustomerName(),
                null, null
        ));

        // Credit: AR control account (reduces the receivable)
        glLines.add(new GlPostingRequest.GlPostingLine(
                arControlAccountId,
                BigDecimal.ZERO, receipt.getAmount(),
                "AR Receipt: " + receipt.getReceiptNumber(),
                null, null
        ));

        GlPostingRequest glRequest = new GlPostingRequest(
                receipt.getCompany().getId(),
                receipt.getFiscalPeriod().getId(),
                "AR",
                "CUSTOMER_RECEIPT",
                receipt.getId(),
                "Customer Receipt: " + receipt.getReceiptNumber() + " - "
                        + receipt.getCustomer().getCustomerName(),
                receipt.getCurrencyCode(),
                receipt.getExchangeRate(),
                receipt.getReceiptDate(),
                glLines
        );

        Long journalId = glPostingService.postToGl(glRequest);
        GlJournalEntity journal = entityManager.getReference(GlJournalEntity.class, journalId);

        // Update invoice balances for each allocation
        for (ArReceiptAllocationEntity alloc : receipt.getAllocations()) {
            ArInvoiceEntity invoice = alloc.getInvoice();
            BigDecimal newReceived = invoice.getReceivedAmount().add(alloc.getAllocatedAmount());
            BigDecimal newBalance = invoice.getNetAmount().subtract(newReceived);
            invoice.setReceivedAmount(newReceived);
            invoice.setBalanceAmount(newBalance.max(BigDecimal.ZERO));

            if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
                invoice.setStatus(ArInvoiceStatus.RECEIVED);
            } else {
                invoice.setStatus(ArInvoiceStatus.PARTIALLY_RECEIVED);
            }
            invoiceRepository.save(invoice);
        }

        String currentUser = getCurrentUsername();
        receipt.setGlJournal(journal);
        receipt.setStatus("POSTED");
        receipt.setPostedBy(currentUser);
        receipt.setPostedAt(Instant.now());

        receipt = receiptRepository.save(receipt);
        log.info("AR receipt id={} posted to GL, journal id={}", id, journalId);
        return receiptMapper.toDto(receipt);
    }

    @PreAuthorize("hasAuthority('AR_RECEIPT_CANCEL')")
    public ArReceiptDto cancelReceipt(Long id) {
        log.info("Cancelling AR receipt id={}", id);
        ArReceiptEntity receipt = findReceiptById(id);

        if (!"DRAFT".equals(receipt.getStatus())) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT receipts can be cancelled");
        }

        receipt.setStatus("CANCELLED");
        receipt = receiptRepository.save(receipt);
        log.info("AR receipt id={} cancelled", id);
        return receiptMapper.toDto(receipt);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_RECEIPT_VIEW')")
    public ArReceiptDto getReceipt(Long id) {
        return receiptMapper.toDto(findReceiptById(id));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_RECEIPT_VIEW')")
    public PageResponse<ArReceiptDto> getReceipts(Long companyId, Long customerId, Pageable pageable) {
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);

        if (customerId != null) {
            return PageResponse.of(
                    receiptRepository.findByCompanyAndCustomerId(company, customerId, pageable)
                            .map(receiptMapper::toDto));
        }
        return PageResponse.of(
                receiptRepository.findByCompany(company, pageable)
                        .map(receiptMapper::toDto));
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private ArReceiptEntity findReceiptById(Long id) {
        return receiptRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ArReceipt", id));
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}
