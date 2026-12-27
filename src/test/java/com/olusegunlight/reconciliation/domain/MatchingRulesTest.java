package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.Matched;
import com.olusegunlight.reconciliation.domain.MatchResult.MatchedGroup;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInBank;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInLedger;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MatchingRulesTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 26);

    private final Reconciler reconciler = new Reconciler();

    @Test
    void oneBankDebitMatchesABatchOfLedgerPayoutsWithTheSameReference() {
        StatementLine batch = bankLine("S1", DAY, "3000.00", Flow.OUT, "BATCH-12");
        List<LedgerLine> payouts = List.of(
                ledgerLine("E1", DAY, "1000.00", Flow.OUT, "BATCH-12"),
                ledgerLine("E2", DAY, "1500.00", Flow.OUT, "BATCH-12"),
                ledgerLine("E3", DAY, "500.00", Flow.OUT, "BATCH-12"));

        List<MatchResult> results = reconciler.reconcile(List.of(batch), payouts);

        assertThat(results).containsExactly(new MatchedGroup(batch, payouts));
        assertThat(results.getFirst().isBreak()).isFalse();
    }

    @Test
    void aBatchWhoseTotalIsWrongIsNotMatched() {
        StatementLine batch = bankLine("S1", DAY, "3000.00", Flow.OUT, "BATCH-12");
        LedgerLine first = ledgerLine("E1", DAY, "1000.00", Flow.OUT, "BATCH-12");
        LedgerLine second = ledgerLine("E2", DAY, "1000.00", Flow.OUT, "BATCH-12");

        assertThat(reconciler.reconcile(List.of(batch), List.of(first, second)))
                .containsExactly(new OnlyInBank(batch), new OnlyInLedger(first), new OnlyInLedger(second));
    }

    @Test
    void aLineWithNoReferenceMatchesByAmountWithinTheDateWindow() {
        StatementLine bank = bankLine("S1", DAY.plusDays(1), "700.00", Flow.IN, null);
        LedgerLine ledger = ledgerLine("E1", DAY, "700.00", Flow.IN, "FLW-7");

        assertThat(reconciler.reconcile(List.of(bank), List.of(ledger))).containsExactly(new Matched(bank, ledger));
    }

    @Test
    void twoEqualCandidatesAreNeverGuessed() {
        StatementLine bank = bankLine("S1", DAY, "500.00", Flow.IN, null);
        LedgerLine first = ledgerLine("E1", DAY, "500.00", Flow.IN, "FLW-1");
        LedgerLine second = ledgerLine("E2", DAY, "500.00", Flow.IN, "FLW-2");

        assertThat(reconciler.reconcile(List.of(bank), List.of(first, second)))
                .containsExactly(new OnlyInBank(bank), new OnlyInLedger(first), new OnlyInLedger(second));
    }

    @Test
    void theResultDoesNotDependOnTheInputOrder() {
        List<StatementLine> bank = new ArrayList<>(List.of(
                bankLine("S1", DAY, "5000.00", Flow.IN, "FLW-1"),
                bankLine("S2", DAY, "700.00", Flow.IN, null),
                bankLine("S3", DAY, "3000.00", Flow.OUT, "BATCH-12"),
                bankLine("S4", DAY, "50.00", Flow.OUT, null)));
        List<LedgerLine> ledger = new ArrayList<>(List.of(
                ledgerLine("E1", DAY, "5000.00", Flow.IN, "FLW-1"),
                ledgerLine("E2", DAY, "700.00", Flow.IN, "FLW-7"),
                ledgerLine("E3", DAY, "1000.00", Flow.OUT, "BATCH-12"),
                ledgerLine("E4", DAY, "2000.00", Flow.OUT, "BATCH-12"),
                ledgerLine("E5", DAY, "999.00", Flow.IN, "FLW-9")));
        List<MatchResult> expected = reconciler.reconcile(bank, ledger);

        Collections.shuffle(bank, new Random(7));
        Collections.shuffle(ledger, new Random(7));

        assertThat(reconciler.reconcile(bank, ledger)).isEqualTo(expected);
    }

    @Test
    void aRuleThatClaimsALineTwiceIsABug() {
        StatementLine bank = bankLine("S1", DAY, "10.00", Flow.IN, "FLW-1");
        LedgerLine ledger = ledgerLine("E1", DAY, "10.00", Flow.IN, "FLW-1");
        MatchRule greedy = (bankLines, ledgerLines) -> List.of(new Matched(bank, ledger), new Matched(bank, ledger));

        assertThatThrownBy(() -> new Reconciler(List.of(greedy)).reconcile(List.of(bank), List.of(ledger)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("S1");
    }

    @Test
    void aBatchSpreadOverTooManyDaysIsNotMatched() {
        StatementLine batch = bankLine("S1", DAY, "2000.00", Flow.OUT, "BATCH-12");
        LedgerLine onTime = ledgerLine("E1", DAY, "1000.00", Flow.OUT, "BATCH-12");
        LedgerLine late = ledgerLine("E2", DAY.plusDays(5), "1000.00", Flow.OUT, "BATCH-12");

        assertThat(reconciler.reconcile(List.of(batch), List.of(onTime, late)))
                .containsExactly(new OnlyInBank(batch), new OnlyInLedger(onTime), new OnlyInLedger(late));
    }

    private static StatementLine bankLine(String id, LocalDate date, String amount, Flow flow, String reference) {
        return new StatementLine(id, date, Money.parse(amount, "NGN"), flow, reference, "transfer");
    }

    private static LedgerLine ledgerLine(String id, LocalDate date, String amount, Flow flow, String reference) {
        return new LedgerLine(id, date, Money.parse(amount, "NGN"), flow, reference);
    }
}
