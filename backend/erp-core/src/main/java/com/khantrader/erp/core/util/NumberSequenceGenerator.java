package com.khantrader.erp.core.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Utility component for generating structured, human-readable document numbers
 * used throughout the Khan Trader ERP system.
 *
 * <p>Document numbers follow the pattern: {@code PREFIX-YYYY-NNNNNN} or
 * {@code PREFIX-YYYY-PP-NNNNNN} where:</p>
 * <ul>
 *   <li>{@code PREFIX} — module/document type abbreviation (e.g., {@code AP-INV})</li>
 *   <li>{@code YYYY}   — four-digit year derived from the document date</li>
 *   <li>{@code PP}     — optional two-digit period number</li>
 *   <li>{@code NNNNNN} — zero-padded sequential number from an Oracle sequence</li>
 * </ul>
 *
 * <p>Examples of generated numbers:</p>
 * <ul>
 *   <li>{@code AP-INV-2024-001234} — Accounts Payable invoice</li>
 *   <li>{@code AR-RCP-2024-000089} — Accounts Receivable receipt</li>
 *   <li>{@code GL-JNL-2024-03-000001} — General Ledger journal with period</li>
 *   <li>{@code PO-2024-000567} — Purchase Order</li>
 * </ul>
 *
 * <p>Each sequence is an Oracle {@code SEQUENCE} object in the ERP schema.
 * The sequence name must be passed by the caller; no implicit mapping exists.
 * This ensures each document type uses its own independent counter.</p>
 */
@Slf4j
@Component
public class NumberSequenceGenerator {

    private static final DateTimeFormatter YEAR_FORMAT = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter YEAR_MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final JdbcTemplate jdbcTemplate;

    /**
     * Constructs a {@code NumberSequenceGenerator} with the provided JDBC template.
     *
     * @param jdbcTemplate the JDBC template used to query Oracle sequences
     */
    public NumberSequenceGenerator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Generates a document number without a period component.
     *
     * <p>Format: {@code PREFIX-YYYY-NNNNNN}</p>
     * <p>Example: {@code AP-INV-2024-001234}</p>
     *
     * @param prefix       the document type prefix (e.g., {@code "AP-INV"})
     * @param documentDate the date of the document, used to extract the year
     * @param sequenceName the fully qualified Oracle sequence name (e.g., {@code "ERP.seq_ap_invoices"})
     * @param padding      the number of digits to zero-pad the sequence number to (typically 6)
     * @return the formatted document number string
     */
    @Transactional
    public String generate(String prefix, LocalDate documentDate, String sequenceName, int padding) {
        long nextVal = nextSequenceValue(sequenceName);
        String year = documentDate.format(YEAR_FORMAT);
        String sequencePart = String.format("%0" + padding + "d", nextVal);
        String docNumber = String.format("%s-%s-%s", prefix, year, sequencePart);
        log.debug("Generated document number: {}", docNumber);
        return docNumber;
    }

    /**
     * Generates a document number that includes the period (month) component.
     *
     * <p>Format: {@code PREFIX-YYYY-MM-NNNNNN}</p>
     * <p>Example: {@code GL-JNL-2024-03-000001}</p>
     *
     * @param prefix        the document type prefix (e.g., {@code "GL-JNL"})
     * @param documentDate  the date of the document, used to extract year and month
     * @param sequenceName  the fully qualified Oracle sequence name
     * @param padding       the number of digits to zero-pad the sequence number to
     * @return the formatted document number string including period
     */
    @Transactional
    public String generateWithPeriod(String prefix, LocalDate documentDate,
                                     String sequenceName, int padding) {
        long nextVal = nextSequenceValue(sequenceName);
        String yearMonth = documentDate.format(YEAR_MONTH_FORMAT);
        String sequencePart = String.format("%0" + padding + "d", nextVal);
        String docNumber = String.format("%s-%s-%s", prefix, yearMonth, sequencePart);
        log.debug("Generated document number with period: {}", docNumber);
        return docNumber;
    }

    /**
     * Generates a document number using default 6-digit padding.
     * Equivalent to {@link #generate(String, LocalDate, String, int)} with {@code padding=6}.
     *
     * @param prefix       the document type prefix
     * @param documentDate the document date
     * @param sequenceName the Oracle sequence name
     * @return the formatted document number
     */
    @Transactional
    public String generate(String prefix, LocalDate documentDate, String sequenceName) {
        return generate(prefix, documentDate, sequenceName, 6);
    }

    /**
     * Peeks at the current (last issued) value of an Oracle sequence without consuming it.
     * Useful for display purposes; do NOT use this value as a document number.
     *
     * @param sequenceName the fully qualified Oracle sequence name
     * @return the current value of the sequence
     */
    public long getCurrentSequenceValue(String sequenceName) {
        String sql = "SELECT " + sequenceName + ".CURRVAL FROM DUAL";
        Long value = jdbcTemplate.queryForObject(sql, Long.class);
        return value != null ? value : 0L;
    }

    /**
     * Retrieves the next value from the specified Oracle sequence.
     *
     * @param sequenceName the fully qualified Oracle sequence name (e.g., {@code "ERP.seq_ap_invoices"})
     * @return the next sequence value
     * @throws org.springframework.jdbc.BadSqlGrammarException if the sequence does not exist
     */
    private long nextSequenceValue(String sequenceName) {
        String sql = "SELECT " + sequenceName + ".NEXTVAL FROM DUAL";
        Long value = jdbcTemplate.queryForObject(sql, Long.class);
        if (value == null) {
            throw new IllegalStateException("Oracle sequence '" + sequenceName + "' returned null");
        }
        return value;
    }
}
