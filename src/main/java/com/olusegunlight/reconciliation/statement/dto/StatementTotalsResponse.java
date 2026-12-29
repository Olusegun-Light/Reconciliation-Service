package com.olusegunlight.reconciliation.statement.dto;

import java.util.List;
import java.util.UUID;

public record StatementTotalsResponse(UUID statementId, List<CurrencyTotals> totals) {
}
