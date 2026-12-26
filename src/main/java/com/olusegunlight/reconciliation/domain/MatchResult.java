package com.olusegunlight.reconciliation.domain;

public sealed interface MatchResult {

    record Matched(StatementLine bank, LedgerLine ledger) implements MatchResult {
    }

    record AmountMismatch(StatementLine bank, LedgerLine ledger) implements MatchResult {
        public Money difference() {
            return bank.signedAmount().minus(ledger.signedAmount());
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
