package com.khantrader.erp.ar.entity;

/**
 * Method by which a customer receipt was collected.
 */
public enum ArReceiptMethod {

    /** Physical cheque received from the customer. */
    CHEQUE,

    /** Direct bank-to-bank transfer (e.g., RTGS, SWIFT). */
    BANK_TRANSFER,

    /** Cash collected in person. */
    CASH,

    /** Online payment transfer via digital channel (e.g., mobile banking, internet banking). */
    ONLINE_TRANSFER
}
