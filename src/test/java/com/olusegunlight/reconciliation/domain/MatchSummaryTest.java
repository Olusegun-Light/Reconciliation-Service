package com.olusegunlight.reconciliation.domain;

import com.olusegunlight.reconciliation.domain.MatchResult.OnlyInLedger;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class MatchSummaryTest {

    @Test
    void describesALedgerLineWithNoBankPartner() {
        LedgerLine ledger = new LedgerLine("E1", LocalDate.of(2026, 12, 26),
                Money.parse("700.00", "NGN"), Flow.IN, "FLW-2");

        assertThat(MatchSummary.describe(new OnlyInLedger(ledger))).isEqualTo("In the ledger only: E1");
    }
}
