package com.olusegunlight.reconciliation.archive.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

@Document("raw_statements")
public record RawStatement(@Id String fileHash, String fileName, String format, long sizeBytes, Instant archivedAt,
                           Map<String, Object> attributes, String content) {
}
