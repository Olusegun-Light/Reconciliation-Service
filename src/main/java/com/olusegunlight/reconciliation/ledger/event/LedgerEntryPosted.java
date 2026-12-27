package com.olusegunlight.reconciliation.ledger.event;

import java.time.Instant;
import java.util.List;

public record LedgerEntryPosted(String entryId, String reference, String description, Instant postedAt,
                                String currency, List<PostingLine> postings) {

    public record PostingLine(String accountId, String direction, long amountMinor) {
    }
}
