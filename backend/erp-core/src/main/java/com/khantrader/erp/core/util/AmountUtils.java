package com.khantrader.erp.core.util;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Utility class providing helper methods for monetary amount calculations
 * throughout the Khan Trader ERP system.
 *
 * <p>All monetary amounts in the ERP are represented as {@link BigDecimal} values.
 * This class provides consistent rounding, currency conversion, and comparison
 * operations. Using this class ensures uniform rounding semantics (HALF_UP) across
 * all modules.</p>
 *
 * <p>Key principles:</p>
 * <ul>
 *   <li>Always round using {@link RoundingMode#HALF_UP} for financial amounts.</li>
 *   <li>Never use {@code double} or {@code float} for monetary values.</li>
 *   <li>Currency decimal places must be respected when rounding.</li>
 * </ul>
 */
@Slf4j
@UtilityClass
public class AmountUtils {

    /** Standard rounding mode used for all financial calculations. */
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

    /** Default number of decimal places for currencies that do not specify otherwise. */
    public static final int DEFAULT_DECIMAL_PLACES = 2;

    /**
     * Rounds a monetary amount to the specified number of decimal places using HALF_UP rounding.
     *
     * @param amount        the amount to round; must not be {@code null}
     * @param decimalPlaces the number of decimal places for the target currency
     * @return the rounded amount
     * @throws IllegalArgumentException if {@code amount} is null
     */
    public static BigDecimal round(BigDecimal amount, int decimalPlaces) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount must not be null");
        }
        return amount.setScale(decimalPlaces, ROUNDING_MODE);
    }

    /**
     * Rounds a monetary amount to the default 2 decimal places using HALF_UP rounding.
     *
     * @param amount the amount to round
     * @return the rounded amount with 2 decimal places
     */
    public static BigDecimal round(BigDecimal amount) {
        return round(amount, DEFAULT_DECIMAL_PLACES);
    }

    /**
     * Converts an amount from one currency to another using the provided exchange rate.
     *
     * <p>The rate represents units of target currency per one unit of source currency.
     * For example, if {@code rate = 278.5} and the source is USD, then 100 USD
     * converts to 27,850 PKR.</p>
     *
     * @param amount        the amount in the source currency; must not be {@code null}
     * @param exchangeRate  the exchange rate (targetCurrency / sourceCurrency); must be positive
     * @param decimalPlaces the number of decimal places to round the result to
     * @return the converted amount, rounded to {@code decimalPlaces}
     * @throws IllegalArgumentException if {@code amount} or {@code exchangeRate} is null,
     *                                  or if {@code exchangeRate} is not positive
     */
    public static BigDecimal convert(BigDecimal amount, BigDecimal exchangeRate, int decimalPlaces) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount must not be null");
        }
        if (exchangeRate == null) {
            throw new IllegalArgumentException("Exchange rate must not be null");
        }
        if (exchangeRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Exchange rate must be positive, got: " + exchangeRate);
        }
        return round(amount.multiply(exchangeRate), decimalPlaces);
    }

    /**
     * Converts an amount using an exchange rate, rounding to 2 decimal places.
     *
     * @param amount       the amount in the source currency
     * @param exchangeRate the exchange rate
     * @return the converted amount rounded to 2 decimal places
     */
    public static BigDecimal convert(BigDecimal amount, BigDecimal exchangeRate) {
        return convert(amount, exchangeRate, DEFAULT_DECIMAL_PLACES);
    }

    /**
     * Converts an amount from base currency to foreign currency by dividing by the exchange rate.
     *
     * <p>The rate must be the same directional rate as used in {@link #convert}: foreign per base.
     * This method performs the inverse operation.</p>
     *
     * @param baseAmount    the amount in the base currency
     * @param exchangeRate  the exchange rate (foreignCurrency / baseCurrency)
     * @param decimalPlaces decimal places of the target foreign currency
     * @return the converted foreign currency amount
     * @throws IllegalArgumentException if the exchange rate is zero or negative
     */
    public static BigDecimal convertToForeign(BigDecimal baseAmount, BigDecimal exchangeRate,
                                              int decimalPlaces) {
        if (baseAmount == null) {
            throw new IllegalArgumentException("Base amount must not be null");
        }
        if (exchangeRate == null || exchangeRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Exchange rate must be positive");
        }
        return round(baseAmount.divide(exchangeRate, 10, ROUNDING_MODE), decimalPlaces);
    }

    /**
     * Checks whether two monetary amounts are equal after rounding both to the same
     * number of decimal places.
     *
     * @param a             first amount
     * @param b             second amount
     * @param decimalPlaces decimal places to compare at
     * @return {@code true} if the rounded amounts are equal
     */
    public static boolean amountsEqual(BigDecimal a, BigDecimal b, int decimalPlaces) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return round(a, decimalPlaces).compareTo(round(b, decimalPlaces)) == 0;
    }

    /**
     * Checks whether two monetary amounts are equal after rounding to 2 decimal places.
     *
     * @param a first amount
     * @param b second amount
     * @return {@code true} if the rounded amounts are equal
     */
    public static boolean amountsEqual(BigDecimal a, BigDecimal b) {
        return amountsEqual(a, b, DEFAULT_DECIMAL_PLACES);
    }

    /**
     * Returns {@code true} if the amount is zero or null.
     *
     * @param amount the amount to check
     * @return {@code true} if null or zero
     */
    public static boolean isZeroOrNull(BigDecimal amount) {
        return amount == null || amount.compareTo(BigDecimal.ZERO) == 0;
    }

    /**
     * Returns {@code true} if the amount is positive (greater than zero).
     *
     * @param amount the amount to check
     * @return {@code true} if positive
     */
    public static boolean isPositive(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * Returns the absolute value of the given amount.
     *
     * @param amount the monetary amount
     * @return the absolute (non-negative) value
     */
    public static BigDecimal abs(BigDecimal amount) {
        if (amount == null) return BigDecimal.ZERO;
        return amount.abs();
    }

    /**
     * Adds two amounts, treating {@code null} as zero.
     *
     * @param a first amount (may be null)
     * @param b second amount (may be null)
     * @return {@code a + b}, where null values are treated as zero
     */
    public static BigDecimal addNullSafe(BigDecimal a, BigDecimal b) {
        BigDecimal safeA = (a == null) ? BigDecimal.ZERO : a;
        BigDecimal safeB = (b == null) ? BigDecimal.ZERO : b;
        return safeA.add(safeB);
    }

    /**
     * Calculates a percentage of an amount, rounded to the specified decimal places.
     *
     * @param amount        the base amount
     * @param percentage    the percentage value (e.g., {@code 17.0} for 17%)
     * @param decimalPlaces decimal places to round the result to
     * @return the percentage portion of the amount
     */
    public static BigDecimal calculatePercentage(BigDecimal amount, BigDecimal percentage,
                                                 int decimalPlaces) {
        if (amount == null || percentage == null) {
            return BigDecimal.ZERO;
        }
        return round(amount.multiply(percentage).divide(BigDecimal.valueOf(100), 10, ROUNDING_MODE),
                decimalPlaces);
    }
}
