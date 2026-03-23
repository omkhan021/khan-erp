package com.khantrader.erp.ap.entity;

/**
 * Lifecycle states for a Post-Dated Cheque (PDC) payable to a vendor.
 */
public enum ApPdcStatus {

    /** Cheque has been issued but the maturity date has not yet arrived. */
    PENDING,

    /** Cheque has been presented to the bank for payment. */
    PRESENTED,

    /** Cheque has been honoured and the funds have cleared. */
    CLEARED,

    /** Cheque has been returned/bounced by the bank. */
    BOUNCED,

    /** Cheque has been cancelled before presentation. */
    CANCELLED
}
