package com.khantrader.erp.ar.service;

import com.khantrader.erp.ar.dto.ArCreditNoteDto;
import com.khantrader.erp.ar.dto.CreateArCreditNoteRequest;
import com.khantrader.erp.ar.entity.ArCreditNoteEntity;
import com.khantrader.erp.ar.entity.ArInvoiceEntity;
import com.khantrader.erp.ar.entity.ArInvoiceStatus;
import com.khantrader.erp.ar.entity.CustomerEntity;
import com.khantrader.erp.ar.repository.ArCreditNoteRepository;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Service for AR credit note management.
 *
 * <p>Credit notes are issued to customers for overbilling corrections or returns.
 * When posted, the GL is updated: debit the AR control account (reducing receivables)
 * and credit the revenue account.</p>
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ArCreditNoteService {

    private final ArCreditNoteRepository creditNoteRepository;
    private final CustomerRepository customerRepository;
    private final ArInvoiceRepository invoiceRepository;
    private final GlPostingService glPostingService;
    private final NumberSequenceGenerator sequenceGenerator;
    private final EntityManager entityManager;

    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_CREATE')")
    public ArCreditNoteDto createCreditNote(CreateArCreditNoteRequest req, Long companyId) {
        log.info("Creating AR credit note for customer={}, company={}", req.customerId(), companyId);

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        CustomerEntity customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new EntityNotFoundException("Customer", req.customerId()));

        if (!customer.isActive()) {
            throw new ValidationException("customerId", "Customer is inactive");
        }

        ArInvoiceEntity originalInvoice = null;
        if (req.originalInvoiceId() != null) {
            originalInvoice = invoiceRepository.findById(req.originalInvoiceId())
                    .orElseThrow(() -> new EntityNotFoundException("ArInvoice",
                            req.originalInvoiceId()));
        }

        String creditNoteNumber = sequenceGenerator.generate(
                "AR-CN", req.creditNoteDate(), "ERP.SEQ_AR_CREDIT_NOTES");

        ArCreditNoteEntity creditNote = ArCreditNoteEntity.builder()
                .company(company)
                .customer(customer)
                .creditNoteNumber(creditNoteNumber)
                .creditNoteDate(req.creditNoteDate())
                .amount(req.amount())
                .reason(req.reason())
                .status("DRAFT")
                .originalInvoice(originalInvoice)
                .build();

        creditNote = creditNoteRepository.save(creditNote);
        log.info("AR credit note created: id={}, number='{}'",
                creditNote.getId(), creditNote.getCreditNoteNumber());
        return toDto(creditNote);
    }

    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_POST')")
    public ArCreditNoteDto postCreditNote(Long id) {
        log.info("Posting AR credit note id={}", id);
        ArCreditNoteEntity creditNote = findCreditNoteById(id);

        if (!"DRAFT".equals(creditNote.getStatus())) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT credit notes can be posted");
        }

        if (creditNote.getCustomer().getArControlAccount() == null) {
            throw new ValidationException("customer.arControlAccount",
                    "Customer does not have an AR control account configured");
        }

        Long arControlAccountId = creditNote.getCustomer().getArControlAccount().getId();

        List<GlPostingRequest.GlPostingLine> glLines = new ArrayList<>();

        // Debit: AR control account (reduces receivable — we owe the customer a credit)
        glLines.add(new GlPostingRequest.GlPostingLine(
                arControlAccountId,
                creditNote.getAmount(), BigDecimal.ZERO,
                "Credit Note Debit AR: " + creditNote.getCreditNoteNumber(),
                null, null
        ));

        // Credit: revenue account — using AR control as a proxy.
        // In production a dedicated revenue or returns account would be used.
        glLines.add(new GlPostingRequest.GlPostingLine(
                arControlAccountId,
                BigDecimal.ZERO, creditNote.getAmount(),
                "Credit Note Revenue: " + creditNote.getCreditNoteNumber()
                        + " - " + creditNote.getReason(),
                null, null
        ));

        // Determine the fiscal period: use the original invoice's fiscal period if available
        Long fiscalPeriodId;
        String currencyCode;
        if (creditNote.getOriginalInvoice() != null
                && creditNote.getOriginalInvoice().getFiscalPeriod() != null) {
            fiscalPeriodId = creditNote.getOriginalInvoice().getFiscalPeriod().getId();
            currencyCode = creditNote.getOriginalInvoice().getCurrencyCode();
        } else {
            throw new ValidationException("fiscalPeriodId",
                    "No fiscal period available for posting; link a fiscal period via original invoice");
        }

        // Fall back to company base currency if invoice currency is null
        if (currencyCode == null || currencyCode.isBlank()) {
            currencyCode = "PKR";
        }

        GlPostingRequest glRequest = new GlPostingRequest(
                creditNote.getCompany().getId(),
                fiscalPeriodId,
                "AR",
                "CUSTOMER_CREDIT_NOTE",
                creditNote.getId(),
                "Customer Credit Note: " + creditNote.getCreditNoteNumber() + " - "
                        + creditNote.getCustomer().getCustomerName(),
                currencyCode,
                BigDecimal.ONE,
                creditNote.getCreditNoteDate(),
                glLines
        );

        Long journalId = glPostingService.postToGl(glRequest);
        GlJournalEntity journal = entityManager.getReference(GlJournalEntity.class, journalId);

        creditNote.setGlJournal(journal);
        creditNote.setStatus("POSTED");

        creditNote = creditNoteRepository.save(creditNote);
        log.info("AR credit note id={} posted to GL, journal id={}", id, journalId);
        return toDto(creditNote);
    }

    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_APPLY')")
    public ArCreditNoteDto applyCreditNoteToInvoice(Long creditNoteId, Long invoiceId,
                                                     BigDecimal amount) {
        log.info("Applying credit note id={} to invoice id={}, amount={}",
                creditNoteId, invoiceId, amount);

        ArCreditNoteEntity creditNote = findCreditNoteById(creditNoteId);
        if (!"POSTED".equals(creditNote.getStatus())) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only POSTED credit notes can be applied to invoices");
        }

        ArInvoiceEntity invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new EntityNotFoundException("ArInvoice", invoiceId));

        if (invoice.getStatus() != ArInvoiceStatus.POSTED
                && invoice.getStatus() != ArInvoiceStatus.PARTIALLY_RECEIVED) {
            throw new ValidationException("invoiceId",
                    "Invoice must be in POSTED or PARTIALLY_RECEIVED status to apply a credit note");
        }

        if (amount.compareTo(creditNote.getAmount()) > 0) {
            throw new ValidationException("amount",
                    "Application amount exceeds credit note amount of " + creditNote.getAmount());
        }

        if (amount.compareTo(invoice.getBalanceAmount()) > 0) {
            throw new ValidationException("amount",
                    "Application amount exceeds invoice balance of " + invoice.getBalanceAmount());
        }

        // Reduce the invoice balance
        BigDecimal newReceived = invoice.getReceivedAmount().add(amount);
        BigDecimal newBalance = invoice.getNetAmount().subtract(newReceived);
        invoice.setReceivedAmount(newReceived);
        invoice.setBalanceAmount(newBalance.max(BigDecimal.ZERO));

        if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
            invoice.setStatus(ArInvoiceStatus.RECEIVED);
        } else {
            invoice.setStatus(ArInvoiceStatus.PARTIALLY_RECEIVED);
        }
        invoiceRepository.save(invoice);

        creditNote.setStatus("APPLIED");
        creditNote = creditNoteRepository.save(creditNote);
        log.info("AR credit note id={} applied to invoice id={}", creditNoteId, invoiceId);
        return toDto(creditNote);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_VIEW')")
    public ArCreditNoteDto getCreditNote(Long id) {
        return toDto(findCreditNoteById(id));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_CREDIT_NOTE_VIEW')")
    public PageResponse<ArCreditNoteDto> getCreditNotes(Long companyId, Long customerId,
                                                         Pageable pageable) {
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        if (customerId != null) {
            return PageResponse.of(
                    creditNoteRepository
                            .findByCompanyAndCustomerId(company, customerId, pageable)
                            .map(this::toDto));
        }
        return PageResponse.of(
                creditNoteRepository.findByCompany(company, pageable).map(this::toDto));
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private ArCreditNoteEntity findCreditNoteById(Long id) {
        return creditNoteRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ArCreditNote", id));
    }

    private ArCreditNoteDto toDto(ArCreditNoteEntity entity) {
        return new ArCreditNoteDto(
                entity.getId(),
                entity.getCreditNoteNumber(),
                entity.getCustomer().getId(),
                entity.getCustomer().getCustomerName(),
                entity.getCreditNoteDate(),
                entity.getAmount(),
                entity.getStatus(),
                entity.getReason()
        );
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}
