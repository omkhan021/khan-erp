package com.khantrader.erp.ar.entity;

/**
 * Escalation level of a dunning letter sent to a customer with overdue invoices.
 *
 * <ul>
 *   <li>LEVEL_1 — first reminder (7–29 days overdue)</li>
 *   <li>LEVEL_2 — second reminder (30–59 days overdue)</li>
 *   <li>LEVEL_3 — final notice (60+ days overdue)</li>
 * </ul>
 */
public enum DunningLevel {

    /** First reminder: invoice 7 to 29 days past due. */
    LEVEL_1,

    /** Second reminder: invoice 30 to 59 days past due. */
    LEVEL_2,

    /** Final notice: invoice 60 or more days past due. */
    LEVEL_3
}
