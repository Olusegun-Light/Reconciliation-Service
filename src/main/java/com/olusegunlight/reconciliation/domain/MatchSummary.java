package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.AmountMismatch;
import com.olusegunlight.reconciliation.domain.MatchResult.DateMismatch;
import com.olusegunlight.reconciliation.domain.MatchResult.Matched;
import com.olusegunlight.reconciliation.domain.MatchResult.MatchedGroup;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInBank;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInLedger;

public final class MatchSummary {

    private MatchSummary() {
    }

    public static String describe(MatchResult result) {
        return switch (result) {
            case Matched(StatementLine bank, _) ->
                    "Matched " + bank.reference();
            case MatchedGroup(StatementLine bank, var ledger) ->
                    "Matched " + bank.reference() + " to " + ledger.size() + " ledger lines";
            case AmountMismatch mismatch ->
                    "Amount differs on " + mismatch.bank().reference()
                            + " by " + mismatch.difference().minor() + " minor units";
            case OnlyInBank(StatementLine bank) ->
                    "In the bank only: " + bank.id() + " (" + bank.narration() + ")";
            case OnlyInLedger(LedgerLine ledger) ->
                    "In the ledger only: " + ledger.entryId();
            case DateMismatch mismatch ->
                    "Dates differ on " + mismatch.bank().reference() + " by " + mismatch.daysApart() + " days";
        };
    }
}
