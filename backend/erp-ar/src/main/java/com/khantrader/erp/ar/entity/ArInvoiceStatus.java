package com.khantrader.erp.ar.entity;

/**
 * Lifecycle status for Accounts Receivable invoices.
 *
 * <p>Invoices move through: DRAFT → SUBMITTED → APPROVED → POSTED,
 * then to PARTIALLY_RECEIVED or RECEIVED as receipts are allocated.</p>
 */
public enum ArInvoiceStatus {

    /** Initial state; invoice is being drafted and not yet submitted for review. */
    DRAFT,

    /** Invoice submitted for approval; no longer editable. */
    SUBMITTED,

    /** Invoice approved by an authorised user; ready for GL posting. */
    APPROVED,

    /** Invoice posted to the General Ledger; open for receipt allocation. */
    POSTED,

    /** Partial receipt has been received against this invoice. */
    PARTIALLY_RECEIVED,

    /** Invoice fully settled — all outstanding balance has been received. */
    RECEIVED,

    /** Invoice has been cancelled and will not be processed further. */
    CANCELLED
}
