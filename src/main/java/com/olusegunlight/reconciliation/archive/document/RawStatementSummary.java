package com.olusegunlight.reconciliation.archive.document;

import java.time.Instant;

public record RawStatementSummary(String fileHash, String fileName, String format, long sizeBytes,
                                  Instant archivedAt) {
}
