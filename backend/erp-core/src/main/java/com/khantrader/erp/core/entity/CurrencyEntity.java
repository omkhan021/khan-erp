package com.khantrader.erp.core.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Represents an ISO 4217 currency supported by the ERP system.
 *
 * <p>The currency code (e.g., {@code PKR}, {@code USD}, {@code EUR}) serves as the
 * natural primary key. Only one currency should be flagged as the base currency for
 * each company; multi-currency transactions are handled via {@link ExchangeRateEntity}.</p>
 *
 * <p>Note: This entity uses a {@code String} primary key ({@code currency_code}) rather
 * than a surrogate integer key, as ISO currency codes are stable natural identifiers.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "currencies", schema = "ERP")
public class CurrencyEntity {

    /**
     * ISO 4217 three-letter currency code (e.g., {@code PKR}, {@code USD}).
     * This is the natural primary key for currencies.
     */
    @Id
    @Column(name = "currency_code", nullable = false, length = 3, updatable = false)
    private String currencyCode;

    /**
     * Full name of the currency (e.g., "Pakistani Rupee", "US Dollar").
     */
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /**
     * Currency symbol for display purposes (e.g., {@code Rs}, {@code $}, {@code €}).
     */
    @Column(name = "symbol", nullable = false, length = 10)
    private String symbol;

    /**
     * Number of decimal places used when rounding monetary amounts in this currency.
     * For example, PKR uses 2, JPY uses 0.
     */
    @Column(name = "decimal_places", nullable = false)
    private Integer decimalPlaces;

    /**
     * Whether this currency is the base (functional) currency for the system.
     * Typically only one currency should have this set to {@code true}.
     */
    @Column(name = "is_base_currency", nullable = false)
    private boolean baseCurrency = false;

    /**
     * Whether this currency is currently active and available for use in transactions.
     */
    @Column(name = "active", nullable = false)
    private boolean active = true;
}
