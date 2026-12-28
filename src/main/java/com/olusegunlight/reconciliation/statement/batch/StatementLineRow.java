package com.olusegunlight.reconciliation.statement.batch;

import com.olusegunlight.reconciliation.domain.StatementLine;

public record StatementLineRow(int lineNumber, StatementLine line) {
}
