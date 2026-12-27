package com.olusegunlight.reconciliation.ledger.event;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.ledger.event.LedgerEntryPosted.PostingLine;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SettlementMovementTest {

    private static final String BANK = "asset:bank-settlement";
    private static final ZoneId LAGOS = ZoneId.of("Africa/Lagos");

    @Test
    void aDepositIsMoneyIntoTheBank() {
        LedgerEntryPosted deposit = event("E1", "FLW-1", "2026-12-26T10:00:00Z",
                new PostingLine(BANK, "DEBIT", 500_000), new PostingLine("wallet:ada", "CREDIT", 500_000));

        assertThat(SettlementMovement.from(deposit, BANK, LAGOS)).contains(new SettlementMovement(
                "E1", LocalDate.of(2026, 12, 26), 500_000, "NGN", Flow.IN, "FLW-1"));
    }

    @Test
    void aWithdrawalIsMoneyOutOfTheBank() {
        LedgerEntryPosted withdrawal = event("E2", null, "2026-12-26T10:00:00Z",
                new PostingLine("wallet:ada", "DEBIT", 20_000), new PostingLine(BANK, "CREDIT", 20_000));

        assertThat(SettlementMovement.from(withdrawal, BANK, LAGOS))
                .hasValueSatisfying(movement -> assertThat(movement.flow()).isEqualTo(Flow.OUT));
    }

    @Test
    void aTransferBetweenWalletsNeverTouchesTheBank() {
        LedgerEntryPosted transfer = event("E3", null, "2026-12-26T10:00:00Z",
                new PostingLine("wallet:ada", "DEBIT", 1_000), new PostingLine("wallet:obi", "CREDIT", 1_000));

        assertThat(SettlementMovement.from(transfer, BANK, LAGOS)).isEmpty();
    }

    @Test
    void lateEveningUtcIsAlreadyTomorrowInLagos() {
        LedgerEntryPosted deposit = event("E4", "FLW-4", "2026-12-26T23:30:00Z",
                new PostingLine(BANK, "DEBIT", 100), new PostingLine("wallet:ada", "CREDIT", 100));

        assertThat(SettlementMovement.from(deposit, BANK, LAGOS))
                .hasValueSatisfying(movement -> assertThat(movement.postedOn()).isEqualTo(LocalDate.of(2026, 12, 27)));
    }

    private static LedgerEntryPosted event(String id, String reference, String postedAt, PostingLine... postings) {
        return new LedgerEntryPosted(id, reference, "test", Instant.parse(postedAt), "NGN", List.of(postings));
    }
}
