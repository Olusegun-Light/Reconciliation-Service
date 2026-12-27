package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.MatchedGroup;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class BatchReferenceRule implements MatchRule {

    @Override
    public List<MatchResult> match(List<StatementLine> bank, List<LedgerLine> ledger) {
        Map<String, List<LedgerLine>> ledgerByReference = ledger.stream()
                .collect(Collectors.groupingBy(LedgerLine::reference));

        List<MatchResult> results = new ArrayList<>();
        for (StatementLine line : bank) {
            List<LedgerLine> group = ledgerByReference.getOrDefault(line.reference(), List.of());
            if (group.size() >= 2
                    && total(group).equals(line.signedAmount())
                    && allWithinWindow(line, group)) {
                results.add(new MatchedGroup(line, group));
                ledgerByReference.remove(line.reference());
            }
        }
        return results;
    }

    private static boolean allWithinWindow(StatementLine bank, List<LedgerLine> group) {
        return group.stream()
                .allMatch(entry -> Math.abs(ChronoUnit.DAYS.between(bank.valueDate(), entry.postedOn()))
                        <= DATE_TOLERANCE_DAYS);
    }

    private static Money total(List<LedgerLine> group) {
        return group.stream()
                .map(LedgerLine::signedAmount)
                .reduce(Money::plus)
                .orElseThrow();
    }
}
