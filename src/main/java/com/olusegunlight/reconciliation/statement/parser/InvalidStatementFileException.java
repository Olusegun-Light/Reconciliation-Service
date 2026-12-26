package com.olusegunlight.reconciliation.statement.parser;

import java.util.List;

public class InvalidStatementFileException extends RuntimeException {

    private final List<LineError> errors;

    public InvalidStatementFileException(List<LineError> errors) {
        super("The file has " + errors.size() + " invalid line(s)");
        this.errors = List.copyOf(errors);
    }

    public List<LineError> getErrors() {
        return errors;
    }
}
