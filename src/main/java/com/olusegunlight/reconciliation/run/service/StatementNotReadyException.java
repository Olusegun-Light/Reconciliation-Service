package com.olusegunlight.reconciliation.run.service;

import com.olusegunlight.reconciliation.statement.entity.StatementStatus;

import java.util.UUID;

public class StatementNotReadyException extends RuntimeException {

    public StatementNotReadyException(UUID statementId, StatementStatus status) {
        super("Statement " + statementId + " is " + status + "; only COMPLETED statements can be reconciled");
    }
}
