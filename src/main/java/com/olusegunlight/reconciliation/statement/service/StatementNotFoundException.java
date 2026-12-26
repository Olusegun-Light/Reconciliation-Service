package com.olusegunlight.reconciliation.statement.service;

import java.util.UUID;

public class StatementNotFoundException extends RuntimeException {

    public StatementNotFoundException(UUID id) {
        super("No statement with id " + id);
    }
}
