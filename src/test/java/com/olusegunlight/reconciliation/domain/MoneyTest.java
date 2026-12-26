package com.olusegunlight.reconciliation.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void parsesADecimalStringIntoMinorUnits() {
        assertThat(Money.parse("5000.00", "NGN")).isEqualTo(new Money(500_000, "NGN"));
        assertThat(Money.parse(" 12.5 ", "NGN")).isEqualTo(new Money(1_250, "NGN"));
    }

    @Test
    void refusesMoreThanTwoDecimalPlaces() {
        assertThatThrownBy(() -> Money.parse("10.005", "NGN"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("10.005");
    }

    @Test
    void refusesToSubtractDifferentCurrencies() {
        assertThatThrownBy(() -> new Money(100, "NGN").minus(new Money(100, "USD")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch");
    }
}
