package com.olusegunlight.reconciliation.statement.dto;

public record CurrencyTotals(String currency, long totalIn, long totalOut, long net, long lineCount) {
}
