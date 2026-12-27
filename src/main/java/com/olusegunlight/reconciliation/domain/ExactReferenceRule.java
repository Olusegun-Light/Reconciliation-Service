package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.AmountMismatch;
import com.olusegunlight.reconciliation.domain.MatchResult.DateMismatch;
import com.olusegunlight.reconciliation.domain.MatchResult.Matched;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class ExactReferenceRule implements MatchRule {

    @Override
    public List<MatchResult> match(List<StatementLine> bank, List<LedgerLine> ledger) {
        Map<String, Long> bankReferenceCounts = bank.stream()
                .filter(line -> !line.reference().isEmpty())
                .collect(Collectors.groupingBy(StatementLine::reference, Collectors.counting()));
        Map<String, List<LedgerLine>> ledgerByReference = ledger.stream()
                .collect(Collectors.groupingBy(LedgerLine::reference));

        List<MatchResult> results = new ArrayList<>();
        for (StatementLine line : bank) {
            if (bankReferenceCounts.getOrDefault(line.reference(), 0L) != 1) {
                continue;
            }
            List<LedgerLine> candidates = ledgerByReference.getOrDefault(line.reference(), List.of());
            if (candidates.size() == 1) {
                results.add(compare(line, candidates.getFirst()));
            }
        }
        return results;
    }

    static MatchResult compare(StatementLine bank, LedgerLine ledger) {
        if (!bank.signedAmount().equals(ledger.signedAmount())) {
            return new AmountMismatch(bank, ledger);
        }
        DateMismatch dates = new DateMismatch(bank, ledger);
        return dates.daysApart() > DATE_TOLERANCE_DAYS ? dates : new Matched(bank, ledger);
    }
}
