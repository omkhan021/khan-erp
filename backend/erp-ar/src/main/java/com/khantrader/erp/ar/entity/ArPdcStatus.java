package com.khantrader.erp.ar.entity;

/**
 * Lifecycle status for a Post-Dated Cheque (PDC) received from a customer.
 */
public enum ArPdcStatus {

    /** Cheque received but not yet deposited to the bank. */
    PENDING,

    /** Cheque deposited at the bank; awaiting clearance. */
    DEPOSITED,

    /** Cheque cleared — funds confirmed received. */
    CLEARED,

    /** Cheque returned unpaid (bounced). */
    BOUNCED,

    /** Cheque cancelled and will not be deposited. */
    CANCELLED
}
