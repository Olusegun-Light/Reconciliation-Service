package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.AmountMismatch;
import com.olusegunlight.reconciliation.domain.MatchResult.Matched;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInBank;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInLedger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class Reconciler {

    public List<MatchResult> reconcile(List<StatementLine> bank, List<LedgerLine> ledger) {
        Map<String, LedgerLine> ledgerByReference = ledger.stream()
                .collect(Collectors.toMap(LedgerLine::reference, Function.identity()));

        List<MatchResult> results = new ArrayList<>();
        Set<String> usedReferences = new HashSet<>();

        for (StatementLine line : bank) {
            LedgerLine candidate = ledgerByReference.get(line.reference());
            if (candidate == null || !usedReferences.add(candidate.reference())) {
                results.add(new OnlyInBank(line));
            } else {
                results.add(compare(line, candidate));
            }
        }

        ledger.stream()
                .filter(line -> !usedReferences.contains(line.reference()))
                .map(OnlyInLedger::new)
                .forEach(results::add);

        return List.copyOf(results);
    }

    static MatchResult compare(StatementLine bank, LedgerLine ledger) {
        return bank.signedAmount().equals(ledger.signedAmount())
                ? new Matched(bank, ledger)
                : new AmountMismatch(bank, ledger);
    }
}
