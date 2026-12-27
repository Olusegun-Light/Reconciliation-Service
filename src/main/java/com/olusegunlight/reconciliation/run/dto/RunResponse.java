package com.olusegunlight.reconciliation.run.dto;

import com.olusegunlight.reconciliation.run.entity.BreakKind;
import com.olusegunlight.reconciliation.run.entity.ReconciliationRun;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record RunResponse(UUID id, UUID statementId, Instant startedAt, int matched, int breaks,
                          Map<BreakKind, Long> breakdown) {

    public static RunResponse from(ReconciliationRun run, Map<BreakKind, Long> breakdown) {
        return new RunResponse(run.getId(), run.getStatementId(), run.getStartedAt(), run.getMatchedCount(),
                run.getBreakCount(), breakdown);
    }
}
