package com.olusegunlight.reconciliation.run.dto;

import com.olusegunlight.reconciliation.run.entity.ReconciliationRun;

import java.time.Instant;
import java.util.UUID;

public record RunResponse(UUID id, UUID statementId, Instant startedAt, int matched, int breaks) {

    public static RunResponse from(ReconciliationRun run) {
        return new RunResponse(run.getId(), run.getStatementId(), run.getStartedAt(), run.getMatchedCount(),
                run.getBreakCount());
    }
}
