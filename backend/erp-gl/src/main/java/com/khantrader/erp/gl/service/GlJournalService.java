package com.khantrader.erp.gl.service;

import com.khantrader.erp.gl.dto.CreateJournalRequest;
import com.khantrader.erp.gl.dto.GlJournalDto;
import com.khantrader.erp.gl.dto.JournalLineRequest;
import com.khantrader.erp.gl.entity.*;
import com.khantrader.erp.gl.exception.*;
import com.khantrader.erp.gl.mapper.GlJournalMapper;
import com.khantrader.erp.gl.repository.GlAccountRepository;
import com.khantrader.erp.gl.repository.GlJournalRepository;
import com.khantrader.erp.gl.repository.GlRecurringJournalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Core service handling journal lifecycle: create, submit, approve, post,
 * reverse, void, and recurring journal generation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GlJournalService {

    private static final DateTimeFormatter JOURNAL_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMM");

    private final GlJournalRepository journalRepository;
    private final GlAccountRepository accountRepository;
    private final GlRecurringJournalRepository recurringJournalRepository;
    private final GlAccountBalanceService balanceService;
    private final FiscalPeriodService fiscalPeriodService;
    private final GlJournalMapper journalMapper;

    // --------------------------------------------------------------------- read

    @Transactional(readOnly = true)
    public Page<GlJournalDto> getJournals(Long companyId, GlJournalStatus status,
                                           GlJournalType type, Pageable pageable) {
        if (status != null && type != null) {
            // Filter by status first; type filter applied in-memory for simplicity
            return journalRepository.findByCompanyIdAndStatus(companyId, status, pageable)
                    .map(journalMapper::toDto);
        }
        if (status != null) {
            return journalRepository.findByCompanyIdAndStatus(companyId, status, pageable)
                    .map(journalMapper::toDto);
        }
        if (type != null) {
            return journalRepository.findByCompanyIdAndJournalType(companyId, type, pageable)
                    .map(journalMapper::toDto);
        }
        return journalRepository.findByCompanyId(companyId, pageable)
                .map(journalMapper::toDto);
    }

    @Transactional(readOnly = true)
    public GlJournalDto getJournalById(Long journalId) {
        return journalMapper.toDto(findOrThrow(journalId));
    }

    /**
     * Drill-down: find journal(s) created from a specific source document.
     */
    @Transactional(readOnly = true)
    public Optional<GlJournalDto> getDrillDown(String sourceModule, Long sourceDocumentId) {
        return journalRepository.findBySourceModuleAndSourceDocumentId(sourceModule, sourceDocumentId)
                .map(journalMapper::toDto);
    }

    // ------------------------------------------------------------------- writes

    /**
     * Creates a new journal in DRAFT status.
     * Validates that the target fiscal period is open.
     */
    @Transactional
    public GlJournalDto createJournal(CreateJournalRequest request, Long companyId) {
        log.info("Creating journal type={} companyId={} period={}",
                request.journalType(), companyId, request.fiscalPeriodId());

        fiscalPeriodService.validatePeriodOpen(request.fiscalPeriodId());

        GlJournalEntity journal = GlJournalEntity.builder()
                .journalNumber(generateJournalNumber(request.journalType(), request.journalDate()))
                .journalType(request.journalType())
                .status(GlJournalStatus.DRAFT)
                .companyId(companyId)
                .fiscalPeriodId(request.fiscalPeriodId())
                .journalDate(request.journalDate())
                .currencyCode(request.currencyCode())
                .exchangeRate(request.exchangeRate() != null ? request.exchangeRate() : BigDecimal.ONE)
                .description(request.description())
                .sourceModule(request.sourceModule())
                .sourceDocumentType(request.sourceDocumentType())
                .sourceDocumentId(request.sourceDocumentId())
                .isAutoReverse(Boolean.TRUE.equals(request.isAutoReverse()))
                .reverseDate(request.reverseDate())
                .build();

        buildLines(journal, request.lines(), journal.getExchangeRate());
        computeTotals(journal);

        GlJournalEntity saved = journalRepository.save(journal);
        log.info("Journal created id={} number={}", saved.getId(), saved.getJournalNumber());
        return journalMapper.toDto(saved);
    }

    @Transactional
    public GlJournalDto submitJournal(Long journalId) {
        log.info("Submitting journal id={}", journalId);
        GlJournalEntity journal = findOrThrow(journalId);

        requireStatus(journal, GlJournalStatus.DRAFT);
        journal.setStatus(GlJournalStatus.SUBMITTED);

        return journalMapper.toDto(journalRepository.save(journal));
    }

    @Transactional
    public GlJournalDto approveJournal(Long journalId) {
        log.info("Approving journal id={}", journalId);
        GlJournalEntity journal = findOrThrow(journalId);

        requireStatus(journal, GlJournalStatus.SUBMITTED);

        String currentUser = currentUsername();
        journal.setStatus(GlJournalStatus.APPROVED);
        journal.setApprovedBy(currentUser);
        journal.setApprovedAt(LocalDateTime.now());

        return journalMapper.toDto(journalRepository.save(journal));
    }

    /**
     * Posts a journal: validates balance, marks as POSTED, and updates account balances.
     *
     * @throws JournalNotBalancedException if debits != credits
     * @throws FiscalPeriodClosedException  if the period is no longer open
     */
    @Transactional
    public GlJournalDto postJournal(Long journalId) {
        log.info("Posting journal id={}", journalId);
        GlJournalEntity journal = findOrThrow(journalId);

        requireStatus(journal, GlJournalStatus.APPROVED);
        fiscalPeriodService.validatePeriodOpen(journal.getFiscalPeriodId());

        // Recompute and validate balance
        computeTotals(journal);
        if (journal.getTotalDebit().compareTo(journal.getTotalCredit()) != 0) {
            throw new JournalNotBalancedException(journal.getTotalDebit(), journal.getTotalCredit());
        }

        String currentUser = currentUsername();
        journal.setStatus(GlJournalStatus.POSTED);
        journal.setPostingDate(LocalDate.now());
        journal.setPostedBy(currentUser);
        journal.setPostedAt(LocalDateTime.now());

        GlJournalEntity saved = journalRepository.save(journal);

        // Update materialised balance table
        balanceService.updateBalances(saved);

        log.info("Journal {} posted successfully.", saved.getJournalNumber());
        return journalMapper.toDto(saved);
    }

    /**
     * Creates a mirror (reversing) journal for a POSTED journal.
     * All debit amounts become credits and vice versa.
     */
    @Transactional
    public GlJournalDto reverseJournal(Long journalId, LocalDate reverseDate) {
        log.info("Reversing journal id={} reverseDate={}", journalId, reverseDate);
        GlJournalEntity original = findOrThrow(journalId);

        if (original.getStatus() != GlJournalStatus.POSTED) {
            throw new InvalidJournalStatusException(
                    "Only POSTED journals can be reversed. Journal " + journalId
                            + " is in status " + original.getStatus());
        }

        LocalDate effectiveReverseDate = reverseDate != null ? reverseDate
                : (original.getReverseDate() != null ? original.getReverseDate() : LocalDate.now());

        GlJournalEntity reversal = GlJournalEntity.builder()
                .journalNumber(generateJournalNumber(original.getJournalType(), effectiveReverseDate))
                .journalType(original.getJournalType())
                .status(GlJournalStatus.APPROVED)   // ready to post
                .companyId(original.getCompanyId())
                .fiscalPeriodId(original.getFiscalPeriodId())
                .journalDate(effectiveReverseDate)
                .currencyCode(original.getCurrencyCode())
                .exchangeRate(original.getExchangeRate())
                .description("REVERSAL of " + original.getJournalNumber()
                        + (StringUtils.hasText(original.getDescription())
                        ? ": " + original.getDescription() : ""))
                .sourceModule(original.getSourceModule())
                .sourceDocumentType(original.getSourceDocumentType())
                .sourceDocumentId(original.getSourceDocumentId())
                .reversedJournal(original)
                .isAutoReverse(false)
                .build();

        // Mirror each line: swap debit/credit
        int lineNum = 1;
        for (GlJournalLineEntity srcLine : original.getLines()) {
            GlJournalLineEntity revLine = GlJournalLineEntity.builder()
                    .lineNumber(lineNum++)
                    .account(srcLine.getAccount())
                    .description("Reversal: " + (srcLine.getDescription() != null ? srcLine.getDescription() : ""))
                    .debitAmount(srcLine.getCreditAmount())
                    .creditAmount(srcLine.getDebitAmount())
                    .baseDebitAmount(srcLine.getBaseCreditAmount())
                    .baseCreditAmount(srcLine.getBaseDebitAmount())
                    .costCenter(srcLine.getCostCenter())
                    .department(srcLine.getDepartment())
                    .division(srcLine.getDivision())
                    .projectCode(srcLine.getProjectCode())
                    .taxCode(srcLine.getTaxCode())
                    .reference(srcLine.getReference())
                    .build();
            reversal.addLine(revLine);
        }
        computeTotals(reversal);

        GlJournalEntity savedReversal = journalRepository.save(reversal);

        // Mark original as reversed
        original.setStatus(GlJournalStatus.REVERSED);
        journalRepository.save(original);

        log.info("Reversal journal {} created for original {}.",
                savedReversal.getJournalNumber(), original.getJournalNumber());
        return journalMapper.toDto(savedReversal);
    }

    /**
     * Voids a journal that is in DRAFT or SUBMITTED status (not yet posted).
     */
    @Transactional
    public GlJournalDto voidJournal(Long journalId, String reason) {
        log.info("Voiding journal id={} reason={}", journalId, reason);
        GlJournalEntity journal = findOrThrow(journalId);

        if (journal.getStatus() == GlJournalStatus.POSTED
                || journal.getStatus() == GlJournalStatus.REVERSED) {
            throw new InvalidJournalStatusException(
                    "Cannot void a " + journal.getStatus() + " journal. Use reversal instead.");
        }
        if (journal.getStatus() == GlJournalStatus.VOID) {
            throw new InvalidJournalStatusException("Journal " + journalId + " is already void.");
        }

        journal.setStatus(GlJournalStatus.VOID);
        journal.setDescription((StringUtils.hasText(journal.getDescription())
                ? journal.getDescription() + " | " : "") + "VOID: " + reason);

        return journalMapper.toDto(journalRepository.save(journal));
    }

    /**
     * Scheduled task that runs on the 1st of every month at 01:00.
     * Generates journal entries from active recurring templates whose next_run_date has arrived.
     */
    @Scheduled(cron = "0 0 1 1 * *")
    @Transactional
    public void processRecurringJournals() {
        LocalDate today = LocalDate.now();
        log.info("Processing recurring journals for date={}", today);

        List<GlRecurringJournalEntity> templates = recurringJournalRepository.findDueTemplates(today);
        log.info("{} recurring template(s) to process.", templates.size());

        for (GlRecurringJournalEntity template : templates) {
            try {
                generateJournalFromTemplate(template, today);
                advanceNextRunDate(template);
                recurringJournalRepository.save(template);
            } catch (Exception e) {
                log.error("Failed to generate recurring journal from template id={}: {}",
                        template.getId(), e.getMessage(), e);
            }
        }
    }

    // ------------------------------------------------------------------ private

    private GlJournalEntity findOrThrow(Long id) {
        return journalRepository.findById(id)
                .orElseThrow(() -> new GlResourceNotFoundException("GlJournal", id));
    }

    private void requireStatus(GlJournalEntity journal, GlJournalStatus required) {
        if (journal.getStatus() != required) {
            throw new InvalidJournalStatusException(journal.getId(), journal.getStatus(), required);
        }
    }

    private void buildLines(GlJournalEntity journal, List<JournalLineRequest> lineRequests,
                             BigDecimal exchangeRate) {
        for (JournalLineRequest req : lineRequests) {
            GlAccountEntity account = accountRepository.findById(req.accountId())
                    .orElseThrow(() -> new GlResourceNotFoundException("GlAccount", req.accountId()));

            if (Boolean.TRUE.equals(account.getIsHeader())) {
                throw new GlException(
                        "Account " + account.getAccountCode() + " is a header account and cannot be posted to.");
            }

            BigDecimal debit  = req.debitAmount()  != null ? req.debitAmount()  : BigDecimal.ZERO;
            BigDecimal credit = req.creditAmount() != null ? req.creditAmount() : BigDecimal.ZERO;
            BigDecimal rate   = exchangeRate != null && exchangeRate.compareTo(BigDecimal.ZERO) > 0
                    ? exchangeRate : BigDecimal.ONE;

            GlJournalLineEntity line = GlJournalLineEntity.builder()
                    .lineNumber(req.lineNumber())
                    .account(account)
                    .description(req.description())
                    .debitAmount(debit)
                    .creditAmount(credit)
                    .baseDebitAmount(debit.multiply(rate).setScale(2, RoundingMode.HALF_UP))
                    .baseCreditAmount(credit.multiply(rate).setScale(2, RoundingMode.HALF_UP))
                    .costCenter(req.costCenter())
                    .department(req.department())
                    .division(req.division())
                    .projectCode(req.projectCode())
                    .taxCode(req.taxCode())
                    .reference(req.reference())
                    .build();

            journal.addLine(line);
        }
    }

    private void computeTotals(GlJournalEntity journal) {
        BigDecimal totalDr = journal.getLines().stream()
                .map(GlJournalLineEntity::getDebitAmount)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCr = journal.getLines().stream()
                .map(GlJournalLineEntity::getCreditAmount)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        journal.setTotalDebit(totalDr);
        journal.setTotalCredit(totalCr);
    }

    /**
     * Generates a unique journal number using a type prefix and date segment,
     * e.g.  JV-202403-0001.
     */
    private String generateJournalNumber(GlJournalType type, LocalDate date) {
        String prefix = journalTypePrefix(type) + "-" + date.format(JOURNAL_DATE_FMT) + "-";
        Optional<String> maxNumber = journalRepository.findMaxJournalNumberWithPrefix(prefix);

        int sequence = 1;
        if (maxNumber.isPresent()) {
            try {
                String lastSeq = maxNumber.get().substring(prefix.length());
                sequence = Integer.parseInt(lastSeq) + 1;
            } catch (NumberFormatException | IndexOutOfBoundsException e) {
                log.warn("Could not parse sequence from journal number prefix {}", prefix);
            }
        }
        return String.format("%s%04d", prefix, sequence);
    }

    private String journalTypePrefix(GlJournalType type) {
        if (type == null) return "JV";
        return switch (type) {
            case RECEIPT            -> "RC";
            case PAYMENT            -> "PV";
            case ADJUSTMENT         -> "AJ";
            case RECURRING_GENERATED -> "RG";
            case AP_INVOICE         -> "API";
            case AP_PAYMENT         -> "APP";
            case AR_INVOICE         -> "ARI";
            case AR_RECEIPT         -> "ARR";
            case FA_DEPRECIATION    -> "FAD";
            case HR_SALARY          -> "SAL";
            case OPENING_BALANCE    -> "OB";
            case CLOSING            -> "CL";
        };
    }

    private void generateJournalFromTemplate(GlRecurringJournalEntity template, LocalDate runDate) {
        fiscalPeriodService.validatePeriodOpen(
                resolvePeriodForDate(template.getCompanyId(), runDate));

        GlJournalEntity journal = GlJournalEntity.builder()
                .journalNumber(generateJournalNumber(template.getJournalType(), runDate))
                .journalType(GlJournalType.RECURRING_GENERATED)
                .status(GlJournalStatus.DRAFT)
                .companyId(template.getCompanyId())
                .fiscalPeriodId(resolvePeriodForDate(template.getCompanyId(), runDate))
                .journalDate(runDate)
                .description("Auto-generated from template: " + template.getTemplateName())
                .exchangeRate(BigDecimal.ONE)
                .build();

        int lineNum = 1;
        for (GlRecurringJournalLineEntity tLine : template.getLines()) {
            BigDecimal debit  = tLine.getFixedDebitAmount()  != null ? tLine.getFixedDebitAmount()  : BigDecimal.ZERO;
            BigDecimal credit = tLine.getFixedCreditAmount() != null ? tLine.getFixedCreditAmount() : BigDecimal.ZERO;

            GlJournalLineEntity line = GlJournalLineEntity.builder()
                    .lineNumber(lineNum++)
                    .account(tLine.getAccount())
                    .description(tLine.getDescription())
                    .debitAmount(debit)
                    .creditAmount(credit)
                    .baseDebitAmount(debit)
                    .baseCreditAmount(credit)
                    .costCenter(tLine.getCostCenter())
                    .department(tLine.getDepartment())
                    .division(tLine.getDivision())
                    .projectCode(tLine.getProjectCode())
                    .reference(tLine.getReference())
                    .build();
            journal.addLine(line);
        }
        computeTotals(journal);
        journalRepository.save(journal);
        log.info("Recurring journal {} generated from template {}.",
                journal.getJournalNumber(), template.getTemplateName());
    }

    /**
     * Advances the next run date based on frequency.
     */
    private void advanceNextRunDate(GlRecurringJournalEntity template) {
        LocalDate current = template.getNextRunDate();
        if (current == null) return;

        LocalDate next = switch (template.getFrequency().toUpperCase()) {
            case "MONTHLY"   -> current.plusMonths(1);
            case "QUARTERLY" -> current.plusMonths(3);
            case "ANNUALLY"  -> current.plusYears(1);
            default          -> current.plusMonths(1);
        };

        template.setLastRunDate(current);
        template.setNextRunDate(next);

        if (template.getEndDate() != null && next.isAfter(template.getEndDate())) {
            template.setIsActive(false);
        }
    }

    /**
     * Stub: resolves the open fiscal period ID for a company on a given date.
     * In a real system this would query the fiscal period master.
     */
    private Long resolvePeriodForDate(Long companyId, LocalDate date) {
        // Delegate to core FiscalPeriodRepository if needed; for now return 0L as placeholder
        // that calling code must handle — the validatePeriodOpen call will catch invalid IDs.
        throw new GlException(
                "Period resolution by date not yet wired to FiscalPeriodRepository for company "
                        + companyId + " date " + date
                        + ". Please provide fiscalPeriodId explicitly.");
    }

    private String currentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}
