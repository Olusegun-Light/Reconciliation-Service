package com.olusegunlight.reconciliation.domain;

import java.time.LocalDate;
import java.util.Objects;

public record StatementLine(String id, LocalDate valueDate, Money amount, Flow flow, String reference,
                            String narration) {
    public StatementLine {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(valueDate, "valueDate");
        Objects.requireNonNull(flow, "flow");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("Statement amount must be positive: " + amount);
        }
        reference = reference == null ? "" : reference.trim();
        narration = narration == null ? "" : narration;
    }

    public Money signedAmount() {
        return flow == Flow.IN ? amount : amount.negate();
    }
}
