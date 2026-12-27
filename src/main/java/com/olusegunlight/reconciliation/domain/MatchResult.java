package com.olusegunlight.reconciliation.domain;

import java.time.temporal.ChronoUnit;
import java.util.List;

public sealed interface MatchResult {

    record Matched(StatementLine bank, LedgerLine ledger) implements MatchResult {
    }

    record MatchedGroup(StatementLine bank, List<LedgerLine> ledger) implements MatchResult {
        public MatchedGroup {
            ledger = List.copyOf(ledger);
            if (ledger.size() < 2) {
                throw new IllegalArgumentException("A group needs at least two ledger lines");
            }
        }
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
        return switch (this) {
            case Matched _, MatchedGroup _ -> false;
            case AmountMismatch _, DateMismatch _, OnlyInBank _, OnlyInLedger _ -> true;
        };
    }

    default List<StatementLine> bankLines() {
        return switch (this) {
            case Matched(StatementLine bank, _) -> List.of(bank);
            case MatchedGroup(StatementLine bank, _) -> List.of(bank);
            case AmountMismatch(StatementLine bank, _) -> List.of(bank);
            case DateMismatch(StatementLine bank, _) -> List.of(bank);
            case OnlyInBank(StatementLine bank) -> List.of(bank);
            case OnlyInLedger _ -> List.of();
        };
    }

    default List<LedgerLine> ledgerLines() {
        return switch (this) {
            case Matched(_, LedgerLine ledger) -> List.of(ledger);
            case MatchedGroup(_, List<LedgerLine> ledger) -> ledger;
            case AmountMismatch(_, LedgerLine ledger) -> List.of(ledger);
            case DateMismatch(_, LedgerLine ledger) -> List.of(ledger);
            case OnlyInBank _ -> List.of();
            case OnlyInLedger(LedgerLine ledger) -> List.of(ledger);
        };
    }
}
