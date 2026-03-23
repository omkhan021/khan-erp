package com.khantrader.erp.core.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Stores daily or period-average foreign exchange rates between two currencies.
 *
 * <p>Exchange rates are used by all ERP modules to convert foreign-currency amounts
 * into the company's base currency for financial reporting. Two rate types are
 * supported: {@code SPOT} rates (point-in-time) and {@code AVERAGE} rates
 * (used for period-average income statement conversions).</p>
 *
 * <p>The rate represents how many units of {@code toCurrency} equal one unit of
 * {@code fromCurrency}. For example, if fromCurrency=USD, toCurrency=PKR, rate=278.5,
 * then 1 USD = 278.5 PKR.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "exchange_rates", schema = "ERP",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_exchange_rates_pair_date_type",
                        columnNames = {"from_currency", "to_currency", "rate_date", "rate_type"})
        },
        indexes = {
                @Index(name = "idx_exchange_rates_date", columnList = "rate_date"),
                @Index(name = "idx_exchange_rates_from", columnList = "from_currency")
        })
@SequenceGenerator(name = "base_seq", sequenceName = "ERP.seq_exchange_rates", allocationSize = 1)
public class ExchangeRateEntity extends BaseEntity {

    /**
     * The source currency for this exchange rate.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_currency", nullable = false,
            foreignKey = @ForeignKey(name = "fk_exchange_rate_from_currency"))
    private CurrencyEntity fromCurrency;

    /**
     * The target currency for this exchange rate.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_currency", nullable = false,
            foreignKey = @ForeignKey(name = "fk_exchange_rate_to_currency"))
    private CurrencyEntity toCurrency;

    /**
     * The date on which this rate is effective.
     */
    @Column(name = "rate_date", nullable = false)
    private LocalDate rateDate;

    /**
     * The exchange rate value. Represents units of {@code toCurrency} per one unit
     * of {@code fromCurrency}. Must be positive and stored with up to 10 decimal places.
     */
    @Column(name = "rate", nullable = false, precision = 18, scale = 10)
    private BigDecimal rate;

    /**
     * The type of rate: {@code SPOT} for point-in-time rates,
     * {@code AVERAGE} for period-average rates used in income statement translation.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "rate_type", nullable = false, length = 10)
    private RateType rateType;

    /**
     * Supported exchange rate types.
     */
    public enum RateType {
        /** Point-in-time market rate, typically used for balance sheet items. */
        SPOT,
        /** Period-average rate, typically used for income statement items. */
        AVERAGE
    }
}
