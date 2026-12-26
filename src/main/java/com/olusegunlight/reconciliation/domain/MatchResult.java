package com.olusegunlight.reconciliation.domain;

import java.time.temporal.ChronoUnit;

public sealed interface MatchResult {

    record Matched(StatementLine bank, LedgerLine ledger) implements MatchResult {
    }

    record AmountMismatch(StatementLine bank, LedgerLine ledger) implements MatchResult {
        public Money difference() {
            return bank.signedAmount().minus(ledger.signedAmount());
        }
    }

    record DateMismatch(StatementLine bank, LedgerLine ledger) implements MatchResult {
        public long daysApart() {
            return Math.abs(ChronoUnit.DAYS.between(bank.valueDate(), ledger.postedOn()));
        }
    }

    record OnlyInBank(StatementLine bank) implements MatchResult {
    }

    record OnlyInLedger(LedgerLine ledger) implements MatchResult {
    }

    default boolean isBreak() {
        return !(this instanceof Matched);
    }
}
