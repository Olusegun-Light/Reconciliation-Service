package com.olusegunlight.reconciliation.run.dto;

import com.olusegunlight.reconciliation.run.entity.Break;
import com.olusegunlight.reconciliation.run.entity.BreakKind;
import com.olusegunlight.reconciliation.run.entity.BreakStatus;

import java.time.Instant;
import java.util.UUID;

public record BreakResponse(UUID id, BreakKind kind, BreakStatus status, UUID statementLineId, String ledgerEntryId,
                            Long amountDifferenceMinor, Integer daysApart, Instant openedAt) {

    public static BreakResponse from(Break found) {
        return new BreakResponse(found.getId(), found.getKind(), found.getStatus(), found.getStatementLineId(),
                found.getLedgerEntryId(), found.getAmountDifferenceMinor(), found.getDaysApart(),
                found.getOpenedAt());
    }
}
