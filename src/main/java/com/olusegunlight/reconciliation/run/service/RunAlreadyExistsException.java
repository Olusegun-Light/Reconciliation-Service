package com.olusegunlight.reconciliation.run.service;

import java.util.UUID;

public class RunAlreadyExistsException extends RuntimeException {

    public RunAlreadyExistsException(UUID statementId) {
        super("Statement " + statementId + " has already been reconciled");
    }
}
