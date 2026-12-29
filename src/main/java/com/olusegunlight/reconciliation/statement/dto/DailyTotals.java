package com.olusegunlight.reconciliation.statement.dto;

import java.time.LocalDate;

public record DailyTotals(LocalDate valueDate, long totalIn, long totalOut, long lineCount) {
}
