package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.Matched;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public final class AmountAndDateRule implements MatchRule {

    @Override
    public List<MatchResult> match(List<StatementLine> bank, List<LedgerLine> ledger) {
        List<MatchResult> results = new ArrayList<>();
        for (StatementLine line : bank) {
            if (!line.reference().isEmpty()) {
                continue;
            }
            List<LedgerLine> candidates = ledger.stream()
                    .filter(entry -> fits(line, entry))
                    .toList();
            if (candidates.size() != 1) {
                continue;
            }
            LedgerLine candidate = candidates.getFirst();
            long rivals = bank.stream()
                    .filter(other -> other.reference().isEmpty() && fits(other, candidate))
                    .count();
            if (rivals == 1) {
                results.add(new Matched(line, candidate));
            }
        }
        return results;
    }

    private static boolean fits(StatementLine bank, LedgerLine ledger) {
        long daysApart = Math.abs(ChronoUnit.DAYS.between(bank.valueDate(), ledger.postedOn()));
        return bank.signedAmount().equals(ledger.signedAmount()) && daysApart <= DATE_TOLERANCE_DAYS;
    }
}
