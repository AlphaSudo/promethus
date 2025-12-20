package com.prometheus.account.domain.model;

import com.prometheus.account.domain.exception.CurrencyMismatchException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for Money value object.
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
        @DisplayName("should compare money amounts")
        void shouldCompareMoneyAmounts() {
            Money m100 = Money.of("100.00", Currency.USD);
            Money m50 = Money.of("50.00", Currency.USD);
            
            assertThat(m100.isGreaterThan(m50)).isTrue();
            assertThat(m50.isGreaterThan(m100)).isFalse();
            assertThat(m100.isLessThan(m50)).isFalse();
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
    }
}
