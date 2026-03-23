package com.khantrader.erp.gl.exception;

import com.khantrader.erp.gl.entity.GlJournalStatus;

/**
 * Thrown when a lifecycle transition is attempted on a journal whose current
 * status does not permit that transition.
 */
public class InvalidJournalStatusException extends GlException {

    public InvalidJournalStatusException(Long journalId, GlJournalStatus current, GlJournalStatus required) {
        super(String.format(
                "Journal %d cannot be transitioned: expected status %s but found %s.",
                journalId, required, current));
    }

    public InvalidJournalStatusException(String message) {
        super(message);
    }
}
