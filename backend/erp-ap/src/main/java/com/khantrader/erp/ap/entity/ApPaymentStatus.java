package com.khantrader.erp.ap.entity;

/**
 * Lifecycle states for an Accounts Payable payment.
 */
public enum ApPaymentStatus {

    /** Payment has been entered but not yet approved. */
    DRAFT,

    /** Payment has been approved and is ready for GL posting. */
    APPROVED,

    /** Payment has been posted to the General Ledger. */
    POSTED,

    /** Payment has been cancelled. */
    CANCELLED
}
