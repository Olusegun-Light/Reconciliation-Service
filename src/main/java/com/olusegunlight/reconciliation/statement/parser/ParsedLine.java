package com.olusegunlight.reconciliation.statement.parser;

import com.olusegunlight.reconciliation.domain.StatementLine;

public record ParsedLine(int lineNumber, StatementLine line) {
}
