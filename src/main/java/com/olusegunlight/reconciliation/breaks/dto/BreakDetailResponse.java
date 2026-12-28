package com.olusegunlight.reconciliation.breaks.dto;

import com.olusegunlight.reconciliation.breaks.entity.BreakNote;
import com.olusegunlight.reconciliation.run.entity.Break;
import com.olusegunlight.reconciliation.run.entity.BreakKind;
import com.olusegunlight.reconciliation.run.entity.BreakStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BreakDetailResponse(UUID id, UUID runId, BreakKind kind, BreakStatus status, UUID statementLineId,
                                  String ledgerEntryId, Long amountDifferenceMinor, Integer daysApart,
                                  Instant openedAt, String assignedTo, String resolution, String resolvedBy,
                                  Instant resolvedAt, List<NoteResponse> notes) {

    public static BreakDetailResponse from(Break found, List<BreakNote> notes) {
        return new BreakDetailResponse(found.getId(), found.getRunId(), found.getKind(), found.getStatus(),
                found.getStatementLineId(), found.getLedgerEntryId(), found.getAmountDifferenceMinor(),
                found.getDaysApart(), found.getOpenedAt(), found.getAssignedTo(), found.getResolution(),
                found.getResolvedBy(), found.getResolvedAt(), notes.stream().map(NoteResponse::from).toList());
    }
}
