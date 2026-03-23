package com.khantrader.erp.core.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request record for posting a journal entry to the General Ledger from any source module.
 *
 * <p>All ERP sub-modules (AP, AR, FA, HR, etc.) use this record to submit accounting
 * entries to the GL. The {@code sourceModule} and {@code sourceDocumentId} fields form
 * a correlation key that allows the GL to prevent duplicate postings and enables
 * drill-back from journal entries to source documents.</p>
 *
 * <p>Double-entry integrity is enforced: the sum of all {@link GlPostingLine#debitAmount()}
 * values must equal the sum of all {@link GlPostingLine#creditAmount()} values within
 * the service layer validation.</p>
 */
public record GlPostingRequest(

        /**
         * ID of the company for which the posting is being made.
         */
        @NotNull(message = "Company ID is required")
        Long companyId,

        /**
         * ID of the {@link com.khantrader.erp.core.entity.FiscalPeriodEntity} into
         * which this journal entry is posted.
         */
        @NotNull(message = "Fiscal period ID is required")
        Long fiscalPeriodId,

        /**
         * Abbreviation of the source module generating this posting (e.g., {@code "AP"},
         * {@code "AR"}, {@code "FA"}, {@code "HR"}, {@code "MM"}).
         */
        @NotBlank(message = "Source module is required")
        @Size(max = 20, message = "Source module code must not exceed 20 characters")
        String sourceModule,

        /**
         * Type of source document (e.g., {@code "VENDOR_INVOICE"}, {@code "CUSTOMER_PAYMENT"}).
         */
        @NotBlank(message = "Source document type is required")
        @Size(max = 50, message = "Source document type must not exceed 50 characters")
        String sourceDocumentType,

        /**
         * ID of the source document in the originating module's table.
         */
        @NotNull(message = "Source document ID is required")
        Long sourceDocumentId,

        /**
         * Narrative description for the journal entry header.
         */
        @NotBlank(message = "Description is required")
        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        /**
         * ISO 4217 currency code of the transaction amounts on the journal lines.
         */
        @NotBlank(message = "Currency is required")
        @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
        String currency,

        /**
         * Exchange rate from the transaction currency to the base currency.
         * Must be 1.0 when the transaction currency equals the base currency.
         */
        @NotNull(message = "Exchange rate is required")
        @DecimalMin(value = "0.0000000001", message = "Exchange rate must be positive")
        BigDecimal exchangeRate,

        /**
         * The accounting date for this posting. Must fall within the specified fiscal period.
         */
        @NotNull(message = "Posting date is required")
        LocalDate postingDate,

        /**
         * The debit and credit lines of this journal entry. Must contain at least two lines
         * and the total debits must equal total credits.
         */
        @NotNull(message = "Posting lines are required")
        @Size(min = 2, message = "At least two journal lines are required")
        @Valid
        List<GlPostingLine> lines

) {
    /**
     * A single debit or credit line within a {@link GlPostingRequest}.
     *
     * <p>Either {@code debitAmount} or {@code creditAmount} must be non-zero for each line,
     * but not both. The line is a debit if {@code debitAmount > 0} and
     * {@code creditAmount} is zero or null, and vice versa.</p>
     */
    public record GlPostingLine(

            /**
             * ID of the GL account ({@code erp_gl.chart_of_accounts}) to post this line to.
             */
            @NotNull(message = "Account ID is required")
            Long accountId,

            /**
             * Debit amount in the transaction currency. Use {@code BigDecimal.ZERO} for credit lines.
             */
            @NotNull(message = "Debit amount is required")
            @DecimalMin(value = "0.00", message = "Debit amount cannot be negative")
            @Digits(integer = 16, fraction = 4, message = "Debit amount exceeds allowed precision")
            BigDecimal debitAmount,

            /**
             * Credit amount in the transaction currency. Use {@code BigDecimal.ZERO} for debit lines.
             */
            @NotNull(message = "Credit amount is required")
            @DecimalMin(value = "0.00", message = "Credit amount cannot be negative")
            @Digits(integer = 16, fraction = 4, message = "Credit amount exceeds allowed precision")
            BigDecimal creditAmount,

            /**
             * Optional line-level description to supplement the header description.
             */
            @Size(max = 250, message = "Line description must not exceed 250 characters")
            String description,

            /**
             * Optional cost centre code for management accounting allocation.
             */
            @Size(max = 20, message = "Cost centre code must not exceed 20 characters")
            String costCenter,

            /**
             * Optional department code for departmental P&L reporting.
             */
            @Size(max = 20, message = "Department code must not exceed 20 characters")
            String department

    ) {}
}
