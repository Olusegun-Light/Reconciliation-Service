package com.olusegunlight.reconciliation.breaks.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.olusegunlight.reconciliation.breaks.service.AgeBucket;
import com.olusegunlight.reconciliation.run.entity.BreakKind;
import com.olusegunlight.reconciliation.run.entity.BreakStatus;

import java.time.LocalDate;
import java.util.UUID;

@JsonPropertyOrder({"breakId", "runId", "kind", "status", "assignedTo", "openedOn", "daysOpen", "ageBucket",
        "amountDifferenceMinor", "ledgerEntryId"})
public record BreakReportRow(UUID breakId, UUID runId, BreakKind kind, BreakStatus status, String assignedTo,
                             LocalDate openedOn, long daysOpen, AgeBucket ageBucket, Long amountDifferenceMinor,
                             String ledgerEntryId) {
}
