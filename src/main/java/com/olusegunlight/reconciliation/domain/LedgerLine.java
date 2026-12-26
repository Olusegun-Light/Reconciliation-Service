package com.olusegunlight.reconciliation.domain;

import java.time.LocalDate;
import java.util.Objects;

public record LedgerLine(String entryId, LocalDate postedOn, Money amount, Flow flow, String reference) {

    public LedgerLine {
        Objects.requireNonNull(entryId, "entryId");
        Objects.requireNonNull(postedOn, "postedOn");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(flow, "flow");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("Ledger amount must be positive: " + amount);
        }
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("Ledger line needs a reference: " + entryId);
        }
    }

    public Money signedAmount() {
        return flow == Flow.IN ? amount : amount.negate();
    }

}
