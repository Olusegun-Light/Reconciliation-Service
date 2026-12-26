package com.olusegunlight.reconciliation.statement.service;

import java.util.UUID;

public class DuplicateStatementException extends RuntimeException {

    private final UUID existingStatementId;

    public DuplicateStatementException(UUID existingStatementId) {
        super("This file was already imported as statement " + existingStatementId);
        this.existingStatementId = existingStatementId;
    }

    public UUID getExistingStatementId() {
        return existingStatementId;
    }
}
