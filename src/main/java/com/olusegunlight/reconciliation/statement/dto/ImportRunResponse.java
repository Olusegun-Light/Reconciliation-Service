package com.olusegunlight.reconciliation.statement.dto;

import java.time.LocalDateTime;

public record ImportRunResponse(long executionId, String status, LocalDateTime startedAt, long linesRead,
                                long linesWritten, long commits) {
}
