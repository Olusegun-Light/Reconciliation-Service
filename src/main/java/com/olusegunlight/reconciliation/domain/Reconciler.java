package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInBank;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInLedger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Reconciler {

    private static final Comparator<StatementLine> BANK_ORDER =
            Comparator.comparing(StatementLine::valueDate).thenComparing(StatementLine::id);
    private static final Comparator<LedgerLine> LEDGER_ORDER =
            Comparator.comparing(LedgerLine::postedOn).thenComparing(LedgerLine::entryId);

    private final List<MatchRule> rules;

    public Reconciler() {
        this(List.of(new ExactReferenceRule(), new BatchReferenceRule(), new AmountAndDateRule()));
    }

    public Reconciler(List<MatchRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public List<MatchResult> reconcile(List<StatementLine> bank, List<LedgerLine> ledger) {
        List<StatementLine> openBank = new ArrayList<>(bank);
        List<LedgerLine> openLedger = new ArrayList<>(ledger);
        openBank.sort(BANK_ORDER);
        openLedger.sort(LEDGER_ORDER);

        List<MatchResult> results = new ArrayList<>();
        for (MatchRule rule : rules) {
            for (MatchResult result : rule.match(List.copyOf(openBank), List.copyOf(openLedger))) {
                claim(rule, result, openBank, openLedger);
                results.add(result);
            }
        }

        openBank.forEach(line -> results.add(new OnlyInBank(line)));
        openLedger.forEach(line -> results.add(new OnlyInLedger(line)));
        return List.copyOf(results);
    }

    private static void claim(MatchRule rule, MatchResult result,
                              List<StatementLine> openBank, List<LedgerLine> openLedger) {
        for (StatementLine line : result.bankLines()) {
            if (!openBank.remove(line)) {
                throw new IllegalStateException(rule.getClass().getSimpleName() + " claimed bank line "
                        + line.id() + " that was not open");
            }
        }
        for (LedgerLine line : result.ledgerLines()) {
            if (!openLedger.remove(line)) {
                throw new IllegalStateException(rule.getClass().getSimpleName() + " claimed ledger line "
                        + line.entryId() + " that was not open");
            }
        }
    }
}
