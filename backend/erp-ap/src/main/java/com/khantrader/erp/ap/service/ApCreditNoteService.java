package com.khantrader.erp.ap.service;

import com.khantrader.erp.ap.dto.ApCreditNoteDto;
import com.khantrader.erp.ap.dto.CreateApCreditNoteRequest;
import com.khantrader.erp.ap.entity.ApCreditNoteEntity;
import com.khantrader.erp.ap.entity.ApInvoiceEntity;
import com.khantrader.erp.ap.entity.ApInvoiceStatus;
import com.khantrader.erp.ap.entity.SupplierEntity;
import com.khantrader.erp.ap.repository.ApCreditNoteRepository;
import com.khantrader.erp.ap.repository.ApInvoiceRepository;
import com.khantrader.erp.ap.repository.SupplierRepository;
import com.khantrader.erp.core.dto.GlPostingRequest;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.exception.EntityNotFoundException;
import com.khantrader.erp.core.exception.ErpException;
import com.khantrader.erp.core.exception.ErrorCode;
import com.khantrader.erp.core.exception.ValidationException;
import com.khantrader.erp.core.service.GlPostingService;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for AP supplier credit note lifecycle management.
 *
 * <p>Credit notes move through DRAFT → POSTED and can then be applied against
 * outstanding invoices to reduce balances. When posted, a reversing GL journal
 * is created: debit the AP control account and credit the expense account.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApCreditNoteService {

    private final ApCreditNoteRepository creditNoteRepository;
    private final SupplierRepository supplierRepository;
    private final ApInvoiceRepository invoiceRepository;
    private final GlPostingService glPostingService;
    private final EntityManager entityManager;

    /**
     * Creates a new credit note in DRAFT status.
     *
     * @param req       the creation request
     * @param companyId the company scope
     * @return the saved credit note DTO
     */
    @Transactional
    public ApCreditNoteDto createCreditNote(CreateApCreditNoteRequest req, Long companyId) {
        log.info("Creating credit note '{}' for supplier={}, company={}",
                req.creditNoteNumber(), req.supplierId(), companyId);

        SupplierEntity supplier = supplierRepository.findById(req.supplierId())
                .orElseThrow(() -> new EntityNotFoundException("Supplier", req.supplierId()));

        if (!supplier.isActive()) {
            throw new ValidationException("supplierId", "Supplier is inactive");
        }

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);

        ApCreditNoteEntity creditNote = ApCreditNoteEntity.builder()
                .company(company)
                .supplier(supplier)
                .creditNoteNumber(req.creditNoteNumber())
                .creditNoteDate(req.creditNoteDate())
                .amount(req.amount())
                .reason(req.reason())
                .status("DRAFT")
                .build();

        if (req.originalInvoiceId() != null) {
            ApInvoiceEntity originalInvoice = invoiceRepository.findById(req.originalInvoiceId())
                    .orElseThrow(() -> new EntityNotFoundException("ApInvoice", req.originalInvoiceId()));
            creditNote.setOriginalInvoice(originalInvoice);
        }

        creditNote = creditNoteRepository.save(creditNote);
        log.info("Credit note created: id={}, number='{}'", creditNote.getId(), creditNote.getCreditNoteNumber());
        return toDto(creditNote);
    }

    /**
     * Posts a DRAFT credit note to the GL.
     *
     * <p>GL entry: Debit AP control account (reduces liability), Credit expense account
     * (acknowledges the credit from the supplier).</p>
     *
     * @param creditNoteId the credit note to post
     * @return the updated credit note DTO
     */
    @Transactional
    public ApCreditNoteDto postCreditNote(Long creditNoteId) {
        log.info("Posting credit note id={}", creditNoteId);
        ApCreditNoteEntity creditNote = findCreditNoteById(creditNoteId);

        if (!"DRAFT".equals(creditNote.getStatus())) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DRAFT credit notes can be posted; current status: " + creditNote.getStatus());
        }

        if (creditNote.getSupplier().getApControlAccount() == null) {
            throw new ValidationException("supplier.apControlAccount",
                    "Supplier does not have an AP control account configured");
        }

        Long apControlAccountId = creditNote.getSupplier().getApControlAccount().getId();

        // Determine expense/credit account: use the glAccountId from the original invoice's
        // first line if available, otherwise fall back to the AP control account itself
        // (a limitation acknowledged in service scope; a dedicated returns account is ideal).
        Long expenseAccountId = resolveExpenseAccountId(creditNote, apControlAccountId);

        BigDecimal amount = creditNote.getAmount();

        // Debit AP control account (reduces our liability to the supplier)
        // Credit expense/returns account (reverses the original cost)
        List<GlPostingRequest.GlPostingLine> glLines = List.of(
                new GlPostingRequest.GlPostingLine(
                        apControlAccountId,
                        amount, BigDecimal.ZERO,
                        "Credit Note DR AP: " + creditNote.getCreditNoteNumber(),
                        null, null),
                new GlPostingRequest.GlPostingLine(
                        expenseAccountId,
                        BigDecimal.ZERO, amount,
                        "Credit Note CR Expense: " + creditNote.getCreditNoteNumber(),
                        null, null)
        );

        // Use the company's current fiscal period from the credit note date via a reasonable default period
        // The GL service resolves period from postingDate; we need a fiscal period ID.
        // We derive it from the original invoice's fiscal period when available; otherwise use a
        // placeholder approach: pass the company ID and let a dedicated lookup occur.
        Long fiscalPeriodId = resolveFiscalPeriodId(creditNote);

        GlPostingRequest glRequest = new GlPostingRequest(
                creditNote.getCompany().getId(),
                fiscalPeriodId,
                "AP",
                "CREDIT_NOTE",
                creditNote.getId(),
                "Credit Note: " + creditNote.getCreditNoteNumber()
                        + " - " + creditNote.getSupplier().getSupplierName(),
                creditNote.getSupplier().getCurrencyCode() != null
                        ? creditNote.getSupplier().getCurrencyCode() : "PKR",
                BigDecimal.ONE,
                creditNote.getCreditNoteDate(),
                glLines
        );

        Long journalId = glPostingService.postToGl(glRequest);
        GlJournalEntity journal = entityManager.getReference(GlJournalEntity.class, journalId);

        creditNote.setStatus("POSTED");
        creditNote.setGlJournal(journal);
        creditNote = creditNoteRepository.save(creditNote);
        log.info("Credit note id={} posted to GL, journal id={}", creditNoteId, journalId);
        return toDto(creditNote);
    }

    /**
     * Applies a posted credit note (fully or partially) against an open invoice.
     *
     * <p>Validates that the credit note is POSTED and the invoice is eligible
     * (POSTED or PARTIALLY_PAID). Reduces both the invoice balance and the credit
     * note's remaining balance. Updates statuses accordingly.</p>
     *
     * @param creditNoteId the credit note to apply
     * @param invoiceId    the invoice to apply it against
     * @param amount       the amount to apply (must be ≤ remaining balances on both sides)
     */
    @Transactional
    public void applyCreditNoteToInvoice(Long creditNoteId, Long invoiceId, BigDecimal amount) {
        log.info("Applying credit note id={} to invoice id={}, amount={}", creditNoteId, invoiceId, amount);

        ApCreditNoteEntity creditNote = findCreditNoteById(creditNoteId);
        ApInvoiceEntity invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new EntityNotFoundException("ApInvoice", invoiceId));

        // Validate credit note status
        if (!"POSTED".equals(creditNote.getStatus())) {
            throw new ValidationException("creditNoteId",
                    "Credit note must be in POSTED status to be applied; current: " + creditNote.getStatus());
        }

        // Validate invoice status
        if (invoice.getStatus() != ApInvoiceStatus.POSTED
                && invoice.getStatus() != ApInvoiceStatus.PARTIALLY_PAID) {
            throw new ValidationException("invoiceId",
                    "Invoice must be POSTED or PARTIALLY_PAID to accept a credit note application; "
                            + "current: " + invoice.getStatus());
        }

        // Validate amount against credit note remaining balance
        // The credit note entity stores amount; for simplicity we treat the current amount
        // as the remaining balance (a more complete implementation would track remainingAmount separately)
        BigDecimal remainingOnCreditNote = creditNote.getAmount();
        if (amount.compareTo(remainingOnCreditNote) > 0) {
            throw new ValidationException("amount",
                    "Application amount " + amount + " exceeds credit note remaining balance "
                            + remainingOnCreditNote);
        }

        // Validate amount against invoice balance
        if (amount.compareTo(invoice.getBalanceAmount()) > 0) {
            throw new ValidationException("amount",
                    "Application amount " + amount + " exceeds invoice balance "
                            + invoice.getBalanceAmount());
        }

        // Reduce invoice balance
        BigDecimal newInvoicePaid = invoice.getPaidAmount().add(amount);
        BigDecimal newInvoiceBalance = invoice.getNetAmount().subtract(newInvoicePaid);
        invoice.setPaidAmount(newInvoicePaid);
        invoice.setBalanceAmount(newInvoiceBalance);
        invoice.setStatus(newInvoiceBalance.compareTo(BigDecimal.ZERO) == 0
                ? ApInvoiceStatus.PAID : ApInvoiceStatus.PARTIALLY_PAID);
        invoiceRepository.save(invoice);

        // Reduce credit note remaining amount
        BigDecimal newCreditNoteBalance = remainingOnCreditNote.subtract(amount);
        creditNote.setAmount(newCreditNoteBalance);
        creditNote.setStatus(newCreditNoteBalance.compareTo(BigDecimal.ZERO) == 0 ? "APPLIED" : "POSTED");
        creditNoteRepository.save(creditNote);

        log.info("Credit note id={} applied to invoice id={}: invoiceBalance={}, creditNoteBalance={}",
                creditNoteId, invoiceId, newInvoiceBalance, newCreditNoteBalance);
    }

    /**
     * Returns a paginated list of credit notes filtered by company and optionally supplier.
     *
     * @param companyId  the company scope
     * @param supplierId optional supplier filter
     * @param pageable   pagination parameters
     * @return page of credit note DTOs
     */
    @Transactional(readOnly = true)
    public Page<ApCreditNoteDto> getCreditNotes(Long companyId, Long supplierId, Pageable pageable) {
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);

        if (supplierId != null) {
            SupplierEntity supplier = entityManager.getReference(SupplierEntity.class, supplierId);
            List<ApCreditNoteEntity> list = creditNoteRepository.findByCompanyAndSupplier(company, supplier);
            // Manual pagination over list result
            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), list.size());
            List<ApCreditNoteDto> content = list.subList(start, end).stream()
                    .map(this::toDto)
                    .collect(Collectors.toList());
            return new org.springframework.data.domain.PageImpl<>(content, pageable, list.size());
        }

        // Return all for company via findAll with a company filter — use status-based or all
        List<ApCreditNoteEntity> list = creditNoteRepository.findAll().stream()
                .filter(cn -> cn.getCompany().getId().equals(companyId))
                .collect(Collectors.toList());
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), list.size());
        List<ApCreditNoteDto> content = list.subList(start, end).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
        return new org.springframework.data.domain.PageImpl<>(content, pageable, list.size());
    }

    /**
     * Returns a single credit note by ID.
     *
     * @param id the credit note ID
     * @return the credit note DTO
     */
    @Transactional(readOnly = true)
    public ApCreditNoteDto getCreditNote(Long id) {
        return toDto(findCreditNoteById(id));
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private ApCreditNoteEntity findCreditNoteById(Long id) {
        return creditNoteRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ApCreditNote", id));
    }

    /**
     * Resolves the expense/returns GL account ID for the credit note GL posting.
     *
     * <p>Uses the first GL account from the original invoice's lines when available;
     * falls back to the AP control account as a safe placeholder.</p>
     */
    private Long resolveExpenseAccountId(ApCreditNoteEntity creditNote, Long apControlAccountId) {
        if (creditNote.getOriginalInvoice() != null
                && creditNote.getOriginalInvoice().getLines() != null
                && !creditNote.getOriginalInvoice().getLines().isEmpty()
                && creditNote.getOriginalInvoice().getLines().get(0).getGlAccount() != null) {
            return creditNote.getOriginalInvoice().getLines().get(0).getGlAccount().getId();
        }
        return apControlAccountId;
    }

    /**
     * Resolves the fiscal period ID to use for the GL posting.
     *
     * <p>Derives the period from the original invoice when available; otherwise falls back
     * to the first open period found via a rough date-based heuristic. In a full
     * implementation a FiscalPeriodService lookup by date would be used here.</p>
     */
    private Long resolveFiscalPeriodId(ApCreditNoteEntity creditNote) {
        if (creditNote.getOriginalInvoice() != null
                && creditNote.getOriginalInvoice().getFiscalPeriod() != null) {
            return creditNote.getOriginalInvoice().getFiscalPeriod().getId();
        }
        // Fall back: query the most recent POSTED invoice for this supplier's company to get a period
        List<ApInvoiceEntity> recentInvoices = invoiceRepository.findPostedByCompanyAndDateRange(
                creditNote.getCompany().getId(),
                creditNote.getCreditNoteDate().minusMonths(3),
                creditNote.getCreditNoteDate());
        if (!recentInvoices.isEmpty() && recentInvoices.get(0).getFiscalPeriod() != null) {
            return recentInvoices.get(0).getFiscalPeriod().getId();
        }
        throw new ValidationException("fiscalPeriod",
                "Cannot determine fiscal period for credit note. "
                        + "Please post against an invoice with a linked fiscal period.");
    }

    private ApCreditNoteDto toDto(ApCreditNoteEntity entity) {
        return new ApCreditNoteDto(
                entity.getId(),
                entity.getCompany().getId(),
                entity.getSupplier().getId(),
                entity.getSupplier().getSupplierName(),
                entity.getCreditNoteNumber(),
                entity.getCreditNoteDate(),
                entity.getAmount(),
                entity.getReason(),
                entity.getStatus(),
                entity.getOriginalInvoice() != null ? entity.getOriginalInvoice().getId() : null,
                entity.getOriginalInvoice() != null ? entity.getOriginalInvoice().getInvoiceNumber() : null,
                entity.getGlJournal() != null ? entity.getGlJournal().getId() : null,
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
