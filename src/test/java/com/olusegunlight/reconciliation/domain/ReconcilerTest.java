package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.AmountMismatch;
import com.olusegunlight.reconciliation.domain.MatchResult.Matched;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInBank;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInLedger;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReconcilerTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 26);

    private final Reconciler reconciler = new Reconciler();

    @Test
    void sameReferenceAndAmountIsAMatch() {
        StatementLine bank = bankLine("S1", "5000.00", Flow.IN, "FLW-1");
        LedgerLine ledger = ledgerLine("E1", "5000.00", Flow.IN, "FLW-1");

        assertThat(reconciler.reconcile(List.of(bank), List.of(ledger)))
                .containsExactly(new Matched(bank, ledger));
    }

    @Test
    void sameReferenceWithADifferentAmountIsABreak() {
        StatementLine bank = bankLine("S1", "4990.00", Flow.IN, "FLW-1");
        LedgerLine ledger = ledgerLine("E1", "5000.00", Flow.IN, "FLW-1");

        List<MatchResult> results = reconciler.reconcile(List.of(bank), List.of(ledger));

        assertThat(results).containsExactly(new AmountMismatch(bank, ledger));
        assertThat(((AmountMismatch) results.getFirst()).difference()).isEqualTo(new Money(-1_000, "NGN"));
        assertThat(results.getFirst().isBreak()).isTrue();
    }

    @Test
    void oppositeFlowsWithTheSameAmountDoNotMatch() {
        StatementLine bank = bankLine("S1", "5000.00", Flow.OUT, "FLW-1");
        LedgerLine ledger = ledgerLine("E1", "5000.00", Flow.IN, "FLW-1");

        List<MatchResult> results = reconciler.reconcile(List.of(bank), List.of(ledger));

        assertThat(((AmountMismatch) results.getFirst()).difference()).isEqualTo(new Money(-1_000_000, "NGN"));
    }

    @Test
    void linesWithNoPartnerAreReportedOnTheirOwnSide() {
        StatementLine noReference = bankLine("S1", "200.00", Flow.IN, null);
        StatementLine unknown = bankLine("S2", "300.00", Flow.IN, "FLW-9");
        LedgerLine neverArrived = ledgerLine("E1", "700.00", Flow.IN, "FLW-2");

        assertThat(reconciler.reconcile(List.of(noReference, unknown), List.of(neverArrived)))
                .containsExactly(new OnlyInBank(noReference), new OnlyInBank(unknown), new OnlyInLedger(neverArrived));
    }

    private static StatementLine bankLine(String id, String amount, Flow flow, String reference) {
        return new StatementLine(id, DAY, Money.parse(amount, "NGN"), flow, reference, "transfer");
    }

    private static LedgerLine ledgerLine(String id, String amount, Flow flow, String reference) {
        return new LedgerLine(id, DAY, Money.parse(amount, "NGN"), flow, reference);
    }
}
