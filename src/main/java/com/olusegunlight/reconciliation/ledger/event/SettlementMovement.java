package com.olusegunlight.reconciliation.ledger.event;

import com.olusegunlight.reconciliation.domain.Flow;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

public record SettlementMovement(String entryId, LocalDate postedOn, long amountMinor, String currency, Flow flow,
                                 String reference) {

    public static Optional<SettlementMovement> from(LedgerEntryPosted event, String settlementAccount, ZoneId zone) {
        if (event.entryId() == null || event.postedAt() == null || event.postings() == null) {
            throw new IllegalArgumentException("Event is missing entryId, postedAt or postings");
        }
        long net = event.postings().stream()
                .filter(posting -> settlementAccount.equals(posting.accountId()))
                .mapToLong(SettlementMovement::signed)
                .sum();
        if (net == 0) {
            return Optional.empty();
        }
        LocalDate postedOn = event.postedAt().atZone(zone).toLocalDate();
        Flow flow = net > 0 ? Flow.IN : Flow.OUT;
        return Optional.of(new SettlementMovement(event.entryId(), postedOn, Math.abs(net), event.currency(), flow,
                event.reference()));
    }

    private static long signed(LedgerEntryPosted.PostingLine posting) {
        return switch (posting.direction()) {
            case "DEBIT" -> posting.amountMinor();
            case "CREDIT" -> -posting.amountMinor();
            default -> throw new IllegalArgumentException("Unknown direction: " + posting.direction());
        };
    }
}
