package com.khantrader.erp.gl.service;

import com.khantrader.erp.core.service.GlPostingService;
import com.khantrader.erp.core.dto.GlPostingRequest;
import com.khantrader.erp.core.dto.GlPostingRequest.GlPostingLine;
import com.khantrader.erp.gl.dto.CreateJournalRequest;
import com.khantrader.erp.gl.dto.GlJournalDto;
import com.khantrader.erp.gl.dto.JournalLineRequest;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import com.khantrader.erp.gl.entity.GlJournalStatus;
import com.khantrader.erp.gl.entity.GlJournalType;
import com.khantrader.erp.gl.exception.GlResourceNotFoundException;
import com.khantrader.erp.gl.mapper.GlJournalMapper;
import com.khantrader.erp.gl.repository.GlJournalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implements the {@link GlPostingService} interface defined in erp-core.
 * Other modules (AP, AR, HR, FA) call this service to post their accounting
 * entries to the General Ledger without a direct dependency on erp-gl internals.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GlPostingServiceImpl implements GlPostingService {

    private final GlJournalService journalService;
    private final GlJournalRepository journalRepository;
    private final GlJournalMapper journalMapper;

    /**
     * Creates a journal from the posting request and immediately submits,
     * approves and posts it (auto-post flow for system-generated entries).
     *
     * @param request the posting request from a source module
     * @return the ID of the created and posted journal
     */
    @Override
    @Transactional
    public Long postToGl(GlPostingRequest request) {
        log.info("GlPostingServiceImpl.postToGl: source={} docType={} docId={}",
                request.sourceModule(), request.sourceDocumentType(), request.sourceDocumentId());

        AtomicInteger lineCounter = new AtomicInteger(1);
        List<JournalLineRequest> lines = new ArrayList<>();
        for (GlPostingLine l : request.lines()) {
            lines.add(new JournalLineRequest(
                    lineCounter.getAndIncrement(),
                    l.accountId(),
                    l.description(),
                    l.debitAmount(),
                    l.creditAmount(),
                    l.costCenter(),
                    l.department(),
                    null,   // division — not in GlPostingLine; can be added if needed
                    null,   // projectCode — not in GlPostingLine
                    null,   // taxCode
                    null    // reference
            ));
        }

        CreateJournalRequest createRequest = new CreateJournalRequest(
                resolveJournalType(request.sourceModule()),
                request.fiscalPeriodId(),
                request.postingDate(),
                request.currency(),
                request.exchangeRate(),
                request.description(),
                request.sourceModule(),
                request.sourceDocumentType(),
                request.sourceDocumentId(),
                false,
                null,
                lines
        );

        GlJournalDto draft = journalService.createJournal(createRequest, request.companyId());

        // Auto-approve and post for system-generated entries
        GlJournalDto submitted = journalService.submitJournal(draft.id());
        GlJournalDto approved  = journalService.approveJournal(submitted.id());
        GlJournalDto posted    = journalService.postJournal(approved.id());

        log.info("Auto-posted journal {} (id={}) for source {} doc {}.",
                posted.journalNumber(), posted.id(),
                request.sourceModule(), request.sourceDocumentId());
        return posted.id();
    }

    /**
     * Reverses a previously posted GL journal identified by its ID.
     *
     * @param journalId the GL journal ID to reverse
     * @param reason    narrative reason stored in the reversal description
     */
    @Override
    @Transactional
    public void reversePosting(Long journalId, String reason) {
        log.info("GlPostingServiceImpl.reversePosting journalId={} reason={}", journalId, reason);

        GlJournalEntity journal = journalRepository.findById(journalId)
                .orElseThrow(() -> new GlResourceNotFoundException("GlJournal", journalId));

        if (journal.getStatus() != GlJournalStatus.POSTED) {
            log.warn("Journal {} is not in POSTED status ({}); skipping reversal.",
                    journalId, journal.getStatus());
            return;
        }

        GlJournalDto reversal = journalService.reverseJournal(journalId, null);

        // Auto-post the reversal journal
        journalService.postJournal(reversal.id());
        log.info("Reversal journal {} auto-posted for original journal {}.",
                reversal.journalNumber(), journalId);
    }

    /**
     * Voids a posted journal entry without creating a reversing entry.
     * The journal is marked as VOID and account balances are reversed.
     *
     * @param journalId the GL journal ID to void
     */
    @Override
    @Transactional
    public void voidPosting(Long journalId) {
        log.info("GlPostingServiceImpl.voidPosting journalId={}", journalId);

        GlJournalEntity journal = journalRepository.findById(journalId)
                .orElseThrow(() -> new GlResourceNotFoundException("GlJournal", journalId));

        if (journal.getStatus() != GlJournalStatus.POSTED) {
            log.warn("Journal {} is not in POSTED status ({}); cannot void.", journalId, journal.getStatus());
            return;
        }

        journalService.voidJournal(journalId, "Voided via GlPostingService");
        log.info("Journal {} voided successfully.", journalId);
    }

    // ------------------------------------------------------------------ private

    private GlJournalType resolveJournalType(String sourceModule) {
        if (sourceModule == null) return GlJournalType.ADJUSTMENT;
        return switch (sourceModule.toUpperCase()) {
            case "AP"   -> GlJournalType.AP_INVOICE;
            case "AR"   -> GlJournalType.AR_INVOICE;
            case "FA"   -> GlJournalType.FA_DEPRECIATION;
            case "HR"   -> GlJournalType.HR_SALARY;
            default     -> GlJournalType.ADJUSTMENT;
        };
    }
}
