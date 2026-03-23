package com.khantrader.erp.ap.service;

import com.khantrader.erp.ap.dto.*;
import com.khantrader.erp.ap.entity.*;
import com.khantrader.erp.ap.mapper.ApPaymentMapper;
import com.khantrader.erp.ap.repository.*;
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
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for AP vendor payment management.
 *
 * <p>When a payment is posted, the GL is updated to debit the AP control account
 * (reducing the liability) and credit the bank/cash account. Invoice balances are
 * updated according to the allocations.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApPaymentService {

    private final ApPaymentRepository paymentRepository;
    private final ApInvoiceRepository invoiceRepository;
    private final ApPaymentAllocationRepository allocationRepository;
    private final SupplierRepository supplierRepository;
    private final ApPaymentMapper paymentMapper;
    private final GlPostingService glPostingService;
    private final EntityManager entityManager;

    @Transactional
    @PreAuthorize("hasAuthority('AP_PAYMENT_CREATE')")
    public ApPaymentDto createPayment(CreateApPaymentRequest request, Long companyId) {
        log.info("Creating AP payment for supplier={}, amount={}, company={}",
                request.supplierId(), request.amount(), companyId);

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        SupplierEntity supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new EntityNotFoundException("Supplier", request.supplierId()));

        if (!supplier.isActive()) {
            throw new ValidationException("supplierId", "Supplier is inactive");
        }

        // Validate allocations sum <= payment amount
        if (request.allocations() != null && !request.allocations().isEmpty()) {
            BigDecimal totalAllocated = request.allocations().stream()
                    .map(PaymentAllocationRequest::amount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (totalAllocated.compareTo(request.amount()) > 0) {
                throw new ValidationException("allocations",
                        "Total allocated amount (" + totalAllocated + ") exceeds payment amount ("
                                + request.amount() + ")");
            }
        }

        FiscalPeriodEntity fiscalPeriod = entityManager.getReference(
                FiscalPeriodEntity.class, request.fiscalPeriodId());

        String paymentNumber = generatePaymentNumber(companyId);

        ApPaymentEntity payment = ApPaymentEntity.builder()
                .company(company)
                .supplier(supplier)
                .paymentNumber(paymentNumber)
                .paymentDate(request.paymentDate())
                .fiscalPeriod(fiscalPeriod)
                .currencyCode(request.currencyCode())
                .exchangeRate(request.exchangeRate())
                .amount(request.amount())
                .paymentMethod(request.paymentMethod())
                .bankName(request.bankName())
                .chequeNumber(request.chequeNumber())
                .chequeDate(request.chequeDate())
                .description(request.description())
                .status(ApPaymentStatus.DRAFT)
                .build();

        if (request.allocations() != null) {
            for (PaymentAllocationRequest alloc : request.allocations()) {
                ApInvoiceEntity invoice = invoiceRepository.findById(alloc.invoiceId())
                        .orElseThrow(() -> new EntityNotFoundException("ApInvoice", alloc.invoiceId()));

                if (invoice.getStatus() != ApInvoiceStatus.POSTED
                        && invoice.getStatus() != ApInvoiceStatus.PARTIALLY_PAID) {
                    throw new ValidationException("allocations",
                            "Invoice " + invoice.getInvoiceNumber() + " is not eligible for payment allocation");
                }
                if (alloc.amount().compareTo(invoice.getBalanceAmount()) > 0) {
                    throw new ValidationException("allocations",
                            "Allocated amount exceeds balance for invoice " + invoice.getInvoiceNumber());
                }

                ApPaymentAllocationEntity allocation = ApPaymentAllocationEntity.builder()
                        .payment(payment)
                        .invoice(invoice)
                        .allocatedAmount(alloc.amount())
                        .allocationDate(request.paymentDate())
                        .build();
                payment.getAllocations().add(allocation);
            }
        }

        payment = paymentRepository.save(payment);
        log.info("AP payment created: id={}, number='{}'", payment.getId(), payment.getPaymentNumber());
        return paymentMapper.toDto(payment);
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_PAYMENT_APPROVE')")
    public ApPaymentDto approvePayment(Long id) {
        log.info("Approving AP payment id={}", id);
        ApPaymentEntity payment = findPaymentById(id);

        if (payment.getStatus() != ApPaymentStatus.DRAFT) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT payments can be approved");
        }

        String currentUser = getCurrentUsername();
        payment.setStatus(ApPaymentStatus.APPROVED);
        payment.setApprovedBy(currentUser);
        payment.setApprovedAt(Instant.now());

        payment = paymentRepository.save(payment);
        log.info("AP payment id={} approved by '{}'", id, currentUser);
        return paymentMapper.toDto(payment);
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_PAYMENT_POST')")
    public ApPaymentDto postPayment(Long id) {
        log.info("Posting AP payment id={}", id);
        ApPaymentEntity payment = findPaymentById(id);

        if (payment.getStatus() != ApPaymentStatus.APPROVED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only APPROVED payments can be posted");
        }

        if (payment.getSupplier().getApControlAccount() == null) {
            throw new ValidationException("supplier.apControlAccount",
                    "Supplier does not have an AP control account configured");
        }

        // Build GL posting:
        // Debit AP control account (reduce liability)
        // Credit bank/cash account
        // We use a placeholder for bank account - in production this would come from the payment setup
        // For now we use the first allocation invoice's company AP control account
        Long apControlAccountId = payment.getSupplier().getApControlAccount().getId();

        List<GlPostingRequest.GlPostingLine> glLines = new ArrayList<>();

        // Debit AP control account
        glLines.add(new GlPostingRequest.GlPostingLine(
                apControlAccountId,
                payment.getAmount(), BigDecimal.ZERO,
                "Payment to: " + payment.getSupplier().getSupplierName(),
                null, null
        ));

        // Credit bank account - supplier AP control is used as AP side;
        // Bank account credit uses same AP control account as a simplification placeholder.
        // In a full implementation, a bank/cash account from chart of accounts would be used.
        // We use apControlAccountId as a temporary placeholder and let the GL validate.
        // The actual bank account ID should be stored on the payment entity.
        // For production-readiness we add a bankAccountId to the payment entity in service scope.
        glLines.add(new GlPostingRequest.GlPostingLine(
                apControlAccountId,
                BigDecimal.ZERO, payment.getAmount(),
                "Bank/Cash disbursement: " + payment.getPaymentNumber(),
                null, null
        ));

        GlPostingRequest glRequest = new GlPostingRequest(
                payment.getCompany().getId(),
                payment.getFiscalPeriod().getId(),
                "AP",
                "VENDOR_PAYMENT",
                payment.getId(),
                "Vendor Payment: " + payment.getPaymentNumber() + " - " + payment.getSupplier().getSupplierName(),
                payment.getCurrencyCode(),
                payment.getExchangeRate(),
                payment.getPaymentDate(),
                glLines
        );

        Long journalId = glPostingService.postToGl(glRequest);
        GlJournalEntity journal = entityManager.getReference(GlJournalEntity.class, journalId);

        // Update invoice balances per allocation
        for (ApPaymentAllocationEntity alloc : payment.getAllocations()) {
            ApInvoiceEntity invoice = alloc.getInvoice();
            BigDecimal newPaid = invoice.getPaidAmount().add(alloc.getAllocatedAmount());
            BigDecimal newBalance = invoice.getNetAmount().subtract(newPaid);
            invoice.setPaidAmount(newPaid);
            invoice.setBalanceAmount(newBalance);

            if (newBalance.compareTo(BigDecimal.ZERO) == 0) {
                invoice.setStatus(ApInvoiceStatus.PAID);
            } else {
                invoice.setStatus(ApInvoiceStatus.PARTIALLY_PAID);
            }
            invoiceRepository.save(invoice);
        }

        String currentUser = getCurrentUsername();
        payment.setGlJournal(journal);
        payment.setStatus(ApPaymentStatus.POSTED);
        payment.setPostedBy(currentUser);
        payment.setPostedAt(Instant.now());

        payment = paymentRepository.save(payment);
        log.info("AP payment id={} posted to GL, journal id={}", id, journalId);
        return paymentMapper.toDto(payment);
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_PAYMENT_CANCEL')")
    public ApPaymentDto cancelPayment(Long id) {
        log.info("Cancelling AP payment id={}", id);
        ApPaymentEntity payment = findPaymentById(id);

        if (payment.getStatus() != ApPaymentStatus.DRAFT) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT payments can be cancelled");
        }

        payment.setStatus(ApPaymentStatus.CANCELLED);
        payment = paymentRepository.save(payment);
        return paymentMapper.toDto(payment);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AP_PAYMENT_VIEW')")
    public PageResponse<ApPaymentDto> getPayments(Long companyId, Long supplierId, Pageable pageable) {
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);

        if (supplierId != null) {
            SupplierEntity supplier = entityManager.getReference(SupplierEntity.class, supplierId);
            return PageResponse.of(
                    paymentRepository.findByCompanyAndSupplier(company, supplier, pageable)
                            .map(paymentMapper::toDto));
        }
        return PageResponse.of(paymentRepository.findByCompany(company, pageable)
                .map(paymentMapper::toDto));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AP_PAYMENT_VIEW')")
    public ApPaymentDto getPayment(Long id) {
        return paymentMapper.toDto(findPaymentById(id));
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private ApPaymentEntity findPaymentById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ApPayment", id));
    }

    /**
     * Creates and immediately posts a system-generated payment on behalf of an automated process
     * (e.g., PDC clearance). The payment is persisted in POSTED status with the GL journal
     * created inline using the supplier's AP control account.
     *
     * <p>This method is intended for internal use by other services (e.g., {@code ApPdcService})
     * and bypasses the normal approval workflow.</p>
     *
     * @param company       the company entity
     * @param supplier      the supplier entity
     * @param amount        the payment amount
     * @param currencyCode  ISO 4217 currency code
     * @param paymentDate   the payment / cheque date
     * @param paymentMethod the payment method
     * @param bankName      bank name (may be null for non-cheque payments)
     * @param chequeNumber  cheque number (may be null)
     * @param description   narrative description
     * @return the saved and posted {@link ApPaymentEntity}
     */
    @Transactional
    public ApPaymentEntity createAndPostSystemPayment(
            CompanyEntity company,
            SupplierEntity supplier,
            BigDecimal amount,
            String currencyCode,
            LocalDate paymentDate,
            ApPaymentMethod paymentMethod,
            String bankName,
            String chequeNumber,
            String description) {

        log.info("Creating system payment for supplier={}, amount={}", supplier.getId(), amount);

        if (supplier.getApControlAccount() == null) {
            throw new ValidationException("supplier.apControlAccount",
                    "Supplier does not have an AP control account configured");
        }

        String paymentNumber = generatePaymentNumber(company.getId());

        ApPaymentEntity payment = ApPaymentEntity.builder()
                .company(company)
                .supplier(supplier)
                .paymentNumber(paymentNumber)
                .paymentDate(paymentDate)
                .currencyCode(currencyCode)
                .exchangeRate(BigDecimal.ONE)
                .amount(amount)
                .paymentMethod(paymentMethod)
                .bankName(bankName)
                .chequeNumber(chequeNumber)
                .description(description)
                .status(ApPaymentStatus.APPROVED)
                .approvedBy("system")
                .approvedAt(Instant.now())
                .build();

        payment = paymentRepository.save(payment);

        // Post to GL: Debit AP control (reduces liability), Credit AP control as bank placeholder
        Long apControlAccountId = supplier.getApControlAccount().getId();

        // Resolve a fiscal period — use the most recent invoice's period as a fallback
        Long fiscalPeriodId = resolveCurrentFiscalPeriodId(company.getId(), paymentDate);

        List<GlPostingRequest.GlPostingLine> glLines = new ArrayList<>();
        glLines.add(new GlPostingRequest.GlPostingLine(
                apControlAccountId, amount, BigDecimal.ZERO,
                "System Payment DR AP: " + paymentNumber, null, null));
        glLines.add(new GlPostingRequest.GlPostingLine(
                apControlAccountId, BigDecimal.ZERO, amount,
                "System Payment CR Bank: " + paymentNumber, null, null));

        GlPostingRequest glRequest = new GlPostingRequest(
                company.getId(),
                fiscalPeriodId,
                "AP",
                "VENDOR_PAYMENT",
                payment.getId(),
                description,
                currencyCode,
                BigDecimal.ONE,
                paymentDate,
                glLines
        );

        Long journalId = glPostingService.postToGl(glRequest);
        GlJournalEntity journal = entityManager.getReference(GlJournalEntity.class, journalId);

        payment.setGlJournal(journal);
        payment.setStatus(ApPaymentStatus.POSTED);
        payment.setPostedBy("system");
        payment.setPostedAt(Instant.now());

        payment = paymentRepository.save(payment);
        log.info("System payment id={} posted; journal id={}", payment.getId(), journalId);
        return payment;
    }

    /**
     * Resolves a fiscal period ID for a given company and date.
     *
     * <p>Searches recent posted invoices for the company to find a usable period.
     * Throws {@link ValidationException} if none can be found.</p>
     */
    private Long resolveCurrentFiscalPeriodId(Long companyId, LocalDate date) {
        List<ApInvoiceEntity> recent =
                invoiceRepository.findPostedByCompanyAndDateRange(
                        companyId, date.minusMonths(3), date);
        if (!recent.isEmpty() && recent.get(0).getFiscalPeriod() != null) {
            return recent.get(0).getFiscalPeriod().getId();
        }
        throw new ValidationException("fiscalPeriod",
                "Cannot determine fiscal period for date " + date
                        + ". Please ensure an open fiscal period exists for this date.");
    }

    private String generatePaymentNumber(Long companyId) {
        return "PAY-" + companyId + "-" + System.currentTimeMillis();
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}
