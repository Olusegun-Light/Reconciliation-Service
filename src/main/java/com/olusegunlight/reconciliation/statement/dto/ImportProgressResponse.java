package com.olusegunlight.reconciliation.statement.dto;

import com.olusegunlight.reconciliation.statement.entity.StatementStatus;

public record ImportProgressResponse(StatementStatus status, long linesSoFar, String failureReason) {
}
