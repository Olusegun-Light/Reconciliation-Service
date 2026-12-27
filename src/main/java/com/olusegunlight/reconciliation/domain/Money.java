package com.olusegunlight.reconciliation.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record Money(long minor, String currency) {

    public Money {
        Objects.requireNonNull(currency, "currency");
        if (!currency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency must be 3 capital letters: " + currency);
        }
    }

    public static Money parse(String amount, String currency) {
        BigDecimal value = new BigDecimal(amount.trim());
        if (value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("More than 2 decimal places: " + amount);
        }
        return new Money(value.movePointRight(2).longValueExact(), currency);
    }

    public Money negate() {
        return new Money(Math.negateExact(minor), currency);
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        return new Money(Math.addExact(minor, other.minor), currency);
    }

    public Money minus(Money other) {
        requireSameCurrency(other);
        return new Money(Math.subtractExact(minor, other.minor), currency);
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currency mismatch: " + currency + " vs " + other.currency);
        }
    }

    public boolean isPositive() {
        return minor > 0;
    }
}
