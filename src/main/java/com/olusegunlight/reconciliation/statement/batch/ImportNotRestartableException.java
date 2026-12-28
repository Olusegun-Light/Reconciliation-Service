package com.olusegunlight.reconciliation.statement.batch;

import com.olusegunlight.reconciliation.statement.entity.StatementStatus;

import java.util.UUID;

public class ImportNotRestartableException extends RuntimeException {

    public ImportNotRestartableException(UUID statementId, StatementStatus status) {
        super("Statement " + statementId + " is " + status + "; only a FAILED import can be restarted");
    }
}
