package com.olusegunlight.reconciliation.statement.batch;

public class InvalidStatementLineException extends RuntimeException {

    public InvalidStatementLineException(int lineNumber, String problem) {
        super("Line " + lineNumber + ": " + problem);
    }
}
