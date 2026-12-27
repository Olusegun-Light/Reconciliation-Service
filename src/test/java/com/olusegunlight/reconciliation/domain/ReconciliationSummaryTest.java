package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.Matched;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInBank;
import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInLedger;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReconciliationSummaryTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 26);

    @Test
    void countsMatchesAndBreaks() {
        StatementLine bank = new StatementLine("S1", DAY, Money.parse("10.00", "NGN"), Flow.IN, "FLW-1", "");
        LedgerLine ledger = new LedgerLine("E1", DAY, Money.parse("10.00", "NGN"), Flow.IN, "FLW-1");
        StatementLine stray = new StatementLine("S2", DAY, Money.parse("5.00", "NGN"), Flow.IN, "", "");
        LedgerLine missing = new LedgerLine("E2", DAY, Money.parse("7.00", "NGN"), Flow.IN, "FLW-2");

        ReconciliationSummary summary = ReconciliationSummary.of(
                List.of(new Matched(bank, ledger), new OnlyInBank(stray), new OnlyInLedger(missing)));

        assertThat(summary).isEqualTo(new ReconciliationSummary(1, 2));
    }

    @Test
    void anEmptyRunHasZeroOfEach() {
        assertThat(ReconciliationSummary.of(List.of())).isEqualTo(new ReconciliationSummary(0, 0));
    }
}
