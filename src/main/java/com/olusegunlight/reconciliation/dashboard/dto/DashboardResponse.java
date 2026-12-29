package com.olusegunlight.reconciliation.dashboard.dto;

import com.olusegunlight.reconciliation.breaks.service.AgeBucket;

import java.util.Map;

public record DashboardResponse(long statements, Map<AgeBucket, Long> openBreaks, long unclaimedLedgerLines,
                                int ledgerPartitions) {
}
