package com.prometheus.account.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for Currency enum.
 */
class CurrencyTest {

    @Nested
    @DisplayName("Decimal Places")
    class DecimalPlaces {

        @Test
        @DisplayName("fiat currencies should have 2 decimal places")
        void fiatCurrenciesShouldHave2DecimalPlaces() {
            assertThat(Currency.USD.getDecimalPlaces()).isEqualTo(2);
            assertThat(Currency.EUR.getDecimalPlaces()).isEqualTo(2);
            assertThat(Currency.GBP.getDecimalPlaces()).isEqualTo(2);
            assertThat(Currency.EGP.getDecimalPlaces()).isEqualTo(2);
            assertThat(Currency.SAR.getDecimalPlaces()).isEqualTo(2);
            assertThat(Currency.AED.getDecimalPlaces()).isEqualTo(2);
        }

        @Test
        @DisplayName("Bitcoin should have 8 decimal places")
        void bitcoinShouldHave8DecimalPlaces() {
            assertThat(Currency.BTC.getDecimalPlaces()).isEqualTo(8);
        }
    }

    @Nested
    @DisplayName("Display Properties")
    class DisplayProperties {

        @Test
        @DisplayName("USD should have correct properties")
        void usdShouldHaveCorrectProperties() {
            assertThat(Currency.USD.getDisplayName()).isEqualTo("US Dollar");
            assertThat(Currency.USD.getSymbol()).isEqualTo("$");
        }

        @Test
        @DisplayName("EUR should have correct properties")
        void eurShouldHaveCorrectProperties() {
            assertThat(Currency.EUR.getDisplayName()).isEqualTo("Euro");
            assertThat(Currency.EUR.getSymbol()).isEqualTo("€");
        }

        @Test
        @DisplayName("BTC should have correct properties")
        void btcShouldHaveCorrectProperties() {
            assertThat(Currency.BTC.getDisplayName()).isEqualTo("Bitcoin");
            assertThat(Currency.BTC.getSymbol()).isEqualTo("₿");
        }

        @Test
        @DisplayName("EGP should have correct properties")
        void egpShouldHaveCorrectProperties() {
            assertThat(Currency.EGP.getDisplayName()).isEqualTo("Egyptian Pound");
            assertThat(Currency.EGP.getSymbol()).isEqualTo("E£");
        }
    }

    @Nested
    @DisplayName("All Currencies")
    class AllCurrencies {

        @ParameterizedTest
        @EnumSource(Currency.class)
        @DisplayName("every currency should have non-null properties")
        void everyCurrencyShouldHaveNonNullProperties(Currency currency) {
            assertThat(currency.getDisplayName()).isNotNull().isNotBlank();
            assertThat(currency.getSymbol()).isNotNull().isNotBlank();
            assertThat(currency.getDecimalPlaces()).isGreaterThanOrEqualTo(0);
        }

        @Test
        @DisplayName("should have 7 supported currencies")
        void shouldHave7SupportedCurrencies() {
            assertThat(Currency.values()).hasSize(7);
        }
    }
}
