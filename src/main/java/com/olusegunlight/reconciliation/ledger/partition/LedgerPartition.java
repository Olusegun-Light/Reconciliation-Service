package com.olusegunlight.reconciliation.ledger.partition;

public record LedgerPartition(String name, String bounds, long approximateRows) {
}
