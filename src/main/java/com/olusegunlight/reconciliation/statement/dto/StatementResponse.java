package com.olusegunlight.reconciliation.statement.dto;

import com.olusegunlight.reconciliation.statement.entity.Statement;

import java.time.Instant;
import java.util.UUID;

public record StatementResponse(UUID id, String fileName, String fileHash, long sizeBytes, Instant uploadedAt,
                                int lineCount) {

    public static StatementResponse from(Statement statement) {
        return new StatementResponse(statement.getId(), statement.getFileName(), statement.getFileHash(),
                statement.getSizeBytes(), statement.getUploadedAt(), statement.getLineCount());
    }
}
