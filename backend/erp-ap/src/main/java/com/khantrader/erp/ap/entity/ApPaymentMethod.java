package com.khantrader.erp.ap.entity;

/**
 * Payment methods available for Accounts Payable disbursements.
 */
public enum ApPaymentMethod {

    /** Payment by physical cheque. */
    CHEQUE,

    /** Payment via bank transfer / wire transfer. */
    BANK_TRANSFER,

    /** Payment made in cash. */
    CASH,

    /** Payment via online/digital transfer (e.g., RAAST, IBFT). */
    ONLINE_TRANSFER
}
