package com.khantrader.erp.ap.entity;

/**
 * Lifecycle states for an Accounts Payable vendor invoice.
 */
public enum ApInvoiceStatus {

    /** Invoice has been entered but not yet submitted for approval. */
    DRAFT,

    /** Invoice has been submitted and is awaiting approval. */
    SUBMITTED,

    /** Invoice has been approved and is ready for GL posting. */
    APPROVED,

    /** Invoice has been posted to the General Ledger; full balance outstanding. */
    POSTED,

    /** Invoice has been partially paid; some balance remains. */
    PARTIALLY_PAID,

    /** Invoice has been fully paid; zero balance remaining. */
    PAID,

    /** Invoice has been cancelled and is no longer active. */
    CANCELLED
}
