package com.khantrader.erp.core.service;

import com.khantrader.erp.core.dto.GlPostingRequest;

/**
 * Service interface defining the contract for all General Ledger posting operations.
 *
 * <p>All ERP sub-modules (AP, AR, FA, HR, Payroll, etc.) depend on this interface to
 * submit, reverse, and void journal entries. The implementation lives in the
 * {@code erp-gl} module, which is injected at runtime via Spring's dependency injection.</p>
 *
 * <p>Implementations are responsible for:</p>
 * <ul>
 *   <li>Validating that the fiscal period is open before accepting a posting.</li>
 *   <li>Enforcing double-entry integrity (total debits == total credits).</li>
 *   <li>Preventing duplicate postings using the source module/document correlation key.</li>
 *   <li>Generating a unique journal number for each accepted posting.</li>
 *   <li>Converting foreign-currency amounts to base currency using the supplied exchange rate.</li>
 * </ul>
 */
public interface GlPostingService {

    /**
     * Posts a journal entry to the General Ledger on behalf of a source module.
     *
     * <p>This method validates the posting request (open period, balanced entry,
     * no duplicate), creates the journal header and lines, and returns the
     * system-generated journal entry ID.</p>
     *
     * @param request the fully populated posting request including header and lines
     * @return the ID of the newly created journal entry in {@code erp_gl.journal_entries}
     * @throws com.khantrader.erp.core.exception.FiscalPeriodClosedException if the
     *         target fiscal period is not open
     * @throws com.khantrader.erp.core.exception.ValidationException if the entry is
     *         not balanced or fails other business validations
     * @throws com.khantrader.erp.core.exception.ErpException with code
     *         {@link com.khantrader.erp.core.exception.ErrorCode#JOURNAL_ALREADY_POSTED}
     *         if an identical posting (same module + document) already exists
     */
    Long postToGl(GlPostingRequest request);

    /**
     * Creates a reversing journal entry for a previously posted journal.
     *
     * <p>Reversal creates a new journal entry with debits and credits swapped,
     * effectively nullifying the original posting. The original journal entry is
     * updated to reference the reversing entry. The reversal is posted to the
     * currently open period unless the original period is still open.</p>
     *
     * @param journalId the ID of the journal entry to reverse
     * @param reason    human-readable reason for the reversal, stored on the reversing entry
     * @throws com.khantrader.erp.core.exception.EntityNotFoundException if no journal
     *         entry with the given ID exists
     * @throws com.khantrader.erp.core.exception.ErpException with code
     *         {@link com.khantrader.erp.core.exception.ErrorCode#JOURNAL_ALREADY_POSTED}
     *         if the journal has already been reversed or voided
     */
    void reversePosting(Long journalId, String reason);

    /**
     * Voids a posted journal entry, marking it as cancelled without creating a reversing entry.
     *
     * <p>Voiding is only permitted when no downstream documents depend on the journal
     * (e.g., no reconciliation entries reference it). Voided entries are retained in the
     * database for audit purposes but are excluded from all financial reports.</p>
     *
     * @param journalId the ID of the journal entry to void
     * @throws com.khantrader.erp.core.exception.EntityNotFoundException if no journal
     *         entry with the given ID exists
     * @throws com.khantrader.erp.core.exception.ErpException with code
     *         {@link com.khantrader.erp.core.exception.ErrorCode#JOURNAL_ALREADY_POSTED}
     *         if the journal has already been reversed or voided
     * @throws com.khantrader.erp.core.exception.FiscalPeriodClosedException if the
     *         journal's fiscal period is closed and the system does not allow void in closed periods
     */
    void voidPosting(Long journalId);
}
