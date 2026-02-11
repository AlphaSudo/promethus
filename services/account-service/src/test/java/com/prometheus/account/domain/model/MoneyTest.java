package com.prometheus.account.domain.model;

import com.prometheus.account.domain.exception.CurrencyMismatchException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

/**
 * Comprehensive unit tests for Money value object.
 */
class MoneyTest {

    @Nested
    @DisplayName("Creation")
    class Creation {

        @Test
        @DisplayName("should create money with correct scale")
        void shouldCreateMoneyWithCorrectScale() {
            Money money = Money.of("100.123", Currency.USD);

            // USD has 2 decimal places, should round
            assertThat(money.amount().scale()).isEqualTo(2);
            assertThat(money.amount()).isEqualByComparingTo(new BigDecimal("100.12"));
        }

        @Test
        @DisplayName("should create zero money")
        void shouldCreateZeroMoney() {
            Money money = Money.zero(Currency.EUR);

            assertThat(money.amount()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(money.currency()).isEqualTo(Currency.EUR);
        }

        @Test
        @DisplayName("should handle Bitcoin with 8 decimals")
        void shouldHandleBitcoinDecimals() {
            Money money = Money.of("0.12345678", Currency.BTC);

            assertThat(money.amount().scale()).isEqualTo(8);
            assertThat(money.amount()).isEqualByComparingTo(new BigDecimal("0.12345678"));
        }

        @Test
        @DisplayName("should create from BigDecimal")
        void shouldCreateFromBigDecimal() {
            Money money = Money.of(new BigDecimal("250.50"), Currency.GBP);

            assertThat(money.amount()).isEqualByComparingTo(new BigDecimal("250.50"));
            assertThat(money.currency()).isEqualTo(Currency.GBP);
        }

        @Test
        @DisplayName("should create from string amount")
        void shouldCreateFromStringAmount() {
            Money money = Money.of("99.99", Currency.EUR);

            assertThat(money.amount()).isEqualByComparingTo(new BigDecimal("99.99"));
        }

        @Test
        @DisplayName("should reject null amount in factory")
        void shouldRejectNullAmountInFactory() {
            assertThatThrownBy(() -> Money.of((BigDecimal) null, Currency.USD))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("should reject null currency in factory")
        void shouldRejectNullCurrencyInFactory() {
            assertThatThrownBy(() -> Money.of("100.00", null))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("should reject null amount in constructor")
        void shouldRejectNullAmountInConstructor() {
            assertThatThrownBy(() -> new Money(null, Currency.USD))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("Amount cannot be null");
        }

        @Test
        @DisplayName("should reject null currency in constructor")
        void shouldRejectNullCurrencyInConstructor() {
            assertThatThrownBy(() -> new Money(BigDecimal.TEN, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("Currency cannot be null");
        }

        @Test
        @DisplayName("should reject excessive scale in constructor")
        void shouldRejectExcessiveScaleInConstructor() {
            // USD has 2 decimal places, 3 should fail in direct constructor
            BigDecimal threeDecimals = new BigDecimal("100.123");
            assertThatThrownBy(() -> new Money(threeDecimals, Currency.USD))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("scale");
        }

        @Test
        @DisplayName("should accept negative amounts")
        void shouldAcceptNegativeAmounts() {
            Money money = Money.of("-50.00", Currency.USD);
            assertThat(money.amount()).isEqualByComparingTo(new BigDecimal("-50.00"));
        }

        @Test
        @DisplayName("should round amount using HALF_UP for factory method")
        void shouldRoundAmountUsingHalfUp() {
            Money money = Money.of("100.125", Currency.USD);
            // HALF_UP: 100.125 -> 100.13
            assertThat(money.amount()).isEqualByComparingTo(new BigDecimal("100.13"));
        }
    }

    @Nested
    @DisplayName("Arithmetic")
    class Arithmetic {

        @Test
        @DisplayName("should add same currency money")
        void shouldAddSameCurrencyMoney() {
            Money m1 = Money.of("100.00", Currency.USD);
            Money m2 = Money.of("50.00", Currency.USD);

            Money result = m1.add(m2);

            assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("150.00"));
            assertThat(result.currency()).isEqualTo(Currency.USD);
        }

        @Test
        @DisplayName("should subtract same currency money")
        void shouldSubtractSameCurrencyMoney() {
            Money m1 = Money.of("100.00", Currency.EUR);
            Money m2 = Money.of("30.00", Currency.EUR);

            Money result = m1.subtract(m2);

            assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("70.00"));
        }

        @Test
        @DisplayName("should throw on different currency addition")
        void shouldThrowOnDifferentCurrencyAddition() {
            Money usd = Money.of("100.00", Currency.USD);
            Money eur = Money.of("50.00", Currency.EUR);

            assertThatThrownBy(() -> usd.add(eur))
                    .isInstanceOf(CurrencyMismatchException.class)
                    .hasMessageContaining("USD")
                    .hasMessageContaining("EUR");
        }

        @Test
        @DisplayName("should throw on different currency subtraction")
        void shouldThrowOnDifferentCurrencySubtraction() {
            Money usd = Money.of("100.00", Currency.USD);
            Money gbp = Money.of("50.00", Currency.GBP);

            assertThatThrownBy(() -> usd.subtract(gbp))
                    .isInstanceOf(CurrencyMismatchException.class);
        }

        @Test
        @DisplayName("should multiply by factor")
        void shouldMultiplyByFactor() {
            Money money = Money.of("100.00", Currency.USD);

            Money result = money.multiply(new BigDecimal("1.5"));

            assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("150.00"));
            assertThat(result.currency()).isEqualTo(Currency.USD);
        }

        @Test
        @DisplayName("should multiply and scale correctly")
        void shouldMultiplyAndScaleCorrectly() {
            Money money = Money.of("33.33", Currency.USD);

            Money result = money.multiply(new BigDecimal("3"));

            assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("99.99"));
        }

        @Test
        @DisplayName("should allow subtraction resulting in negative")
        void shouldAllowSubtractionResultingInNegative() {
            Money m1 = Money.of("50.00", Currency.USD);
            Money m2 = Money.of("100.00", Currency.USD);

            Money result = m1.subtract(m2);

            assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("-50.00"));
            assertThat(result.isNegative()).isTrue();
        }

        @Test
        @DisplayName("should add zero correctly")
        void shouldAddZeroCorrectly() {
            Money money = Money.of("100.00", Currency.USD);
            Money zero = Money.zero(Currency.USD);

            Money result = money.add(zero);

            assertThat(result).isEqualTo(money);
        }
    }

    @Nested
    @DisplayName("Comparisons")
    class Comparisons {

        @Test
        @DisplayName("should identify positive money")
        void shouldIdentifyPositiveMoney() {
            assertThat(Money.of("100.00", Currency.USD).isPositive()).isTrue();
            assertThat(Money.of("0.01", Currency.USD).isPositive()).isTrue();
            assertThat(Money.zero(Currency.USD).isPositive()).isFalse();
            assertThat(Money.of("-100.00", Currency.USD).isPositive()).isFalse();
        }

        @Test
        @DisplayName("should identify negative money")
        void shouldIdentifyNegativeMoney() {
            assertThat(Money.of("-100.00", Currency.USD).isNegative()).isTrue();
            assertThat(Money.of("-0.01", Currency.USD).isNegative()).isTrue();
            assertThat(Money.zero(Currency.USD).isNegative()).isFalse();
            assertThat(Money.of("100.00", Currency.USD).isNegative()).isFalse();
        }

        @Test
        @DisplayName("should identify zero money")
        void shouldIdentifyZeroMoney() {
            assertThat(Money.zero(Currency.USD).isZero()).isTrue();
            assertThat(Money.of("0.00", Currency.EUR).isZero()).isTrue();
            assertThat(Money.of("0.01", Currency.USD).isZero()).isFalse();
            assertThat(Money.of("-0.01", Currency.USD).isZero()).isFalse();
        }

        @Test
        @DisplayName("should compare money amounts")
        void shouldCompareMoneyAmounts() {
            Money m100 = Money.of("100.00", Currency.USD);
            Money m50 = Money.of("50.00", Currency.USD);

            assertThat(m100.isGreaterThan(m50)).isTrue();
            assertThat(m50.isGreaterThan(m100)).isFalse();
            assertThat(m100.isLessThan(m50)).isFalse();
            assertThat(m50.isLessThan(m100)).isTrue();
        }

        @Test
        @DisplayName("should compare equal amounts")
        void shouldCompareEqualAmounts() {
            Money m1 = Money.of("100.00", Currency.USD);
            Money m2 = Money.of("100.00", Currency.USD);

            assertThat(m1.isGreaterThan(m2)).isFalse();
            assertThat(m1.isLessThan(m2)).isFalse();
            assertThat(m1.isGreaterThanOrEqual(m2)).isTrue();
        }

        @Test
        @DisplayName("should throw on different currency comparison")
        void shouldThrowOnDifferentCurrencyComparison() {
            Money usd = Money.of("100.00", Currency.USD);
            Money eur = Money.of("100.00", Currency.EUR);

            assertThatThrownBy(() -> usd.isGreaterThan(eur))
                    .isInstanceOf(CurrencyMismatchException.class);
            assertThatThrownBy(() -> usd.isLessThan(eur))
                    .isInstanceOf(CurrencyMismatchException.class);
            assertThatThrownBy(() -> usd.isGreaterThanOrEqual(eur))
                    .isInstanceOf(CurrencyMismatchException.class);
        }
    }

    @Nested
    @DisplayName("Unary Operations")
    class UnaryOperations {

        @Test
        @DisplayName("should negate positive amount")
        void shouldNegatePositiveAmount() {
            Money money = Money.of("100.00", Currency.USD);

            Money negated = money.negate();

            assertThat(negated.amount()).isEqualByComparingTo(new BigDecimal("-100.00"));
            assertThat(negated.currency()).isEqualTo(Currency.USD);
        }

        @Test
        @DisplayName("should negate negative amount")
        void shouldNegateNegativeAmount() {
            Money money = Money.of("-50.00", Currency.EUR);

            Money negated = money.negate();

            assertThat(negated.amount()).isEqualByComparingTo(new BigDecimal("50.00"));
        }

        @Test
        @DisplayName("should negate zero")
        void shouldNegateZero() {
            Money money = Money.zero(Currency.USD);

            Money negated = money.negate();

            assertThat(negated.isZero()).isTrue();
        }

        @Test
        @DisplayName("should get absolute value of negative")
        void shouldGetAbsoluteValueOfNegative() {
            Money money = Money.of("-75.00", Currency.GBP);

            Money absolute = money.abs();

            assertThat(absolute.amount()).isEqualByComparingTo(new BigDecimal("75.00"));
        }

        @Test
        @DisplayName("should get absolute value of positive")
        void shouldGetAbsoluteValueOfPositive() {
            Money money = Money.of("75.00", Currency.GBP);

            Money absolute = money.abs();

            assertThat(absolute.amount()).isEqualByComparingTo(new BigDecimal("75.00"));
        }
    }

    @Nested
    @DisplayName("Equality")
    class Equality {

        @Test
        @DisplayName("should be equal for same value")
        void shouldBeEqualForSameValue() {
            Money m1 = Money.of("100.00", Currency.USD);
            Money m2 = Money.of("100.00", Currency.USD);

            assertThat(m1).isEqualTo(m2);
            assertThat(m1.hashCode()).isEqualTo(m2.hashCode());
        }

        @Test
        @DisplayName("should not be equal for different values")
        void shouldNotBeEqualForDifferentValues() {
            Money m1 = Money.of("100.00", Currency.USD);
            Money m2 = Money.of("100.01", Currency.USD);

            assertThat(m1).isNotEqualTo(m2);
        }

        @Test
        @DisplayName("should not be equal for different currencies")
        void shouldNotBeEqualForDifferentCurrencies() {
            Money m1 = Money.of("100.00", Currency.USD);
            Money m2 = Money.of("100.00", Currency.EUR);

            assertThat(m1).isNotEqualTo(m2);
        }

        @Test
        @DisplayName("should not be equal to null")
        void shouldNotBeEqualToNull() {
            Money money = Money.of("100.00", Currency.USD);

            assertThat(money).isNotEqualTo(null);
        }
    }

    @Nested
    @DisplayName("Formatting")
    class Formatting {

        @Test
        @DisplayName("should format with currency symbol")
        void shouldFormatWithCurrencySymbol() {
            Money money = Money.of("1234.56", Currency.USD);

            assertThat(money.toString()).isEqualTo("$1234.56");
        }

        @Test
        @DisplayName("should format with currency code")
        void shouldFormatWithCurrencyCode() {
            Money money = Money.of("1234.56", Currency.EUR);

            assertThat(money.toFormattedString()).isEqualTo("1234.56 EUR");
        }

        @Test
        @DisplayName("should format zero correctly")
        void shouldFormatZeroCorrectly() {
            Money money = Money.zero(Currency.GBP);

            assertThat(money.toString()).isEqualTo("£0.00");
            assertThat(money.toFormattedString()).isEqualTo("0.00 GBP");
        }

        @Test
        @DisplayName("should format Bitcoin with 8 decimals")
        void shouldFormatBitcoinWith8Decimals() {
            Money money = Money.of("1.23456789", Currency.BTC);

            assertThat(money.toFormattedString()).isEqualTo("1.23456789 BTC");
        }
    }
}
