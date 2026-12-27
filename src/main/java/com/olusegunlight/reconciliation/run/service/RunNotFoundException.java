package com.olusegunlight.reconciliation.run.service;

import java.util.UUID;

public class RunNotFoundException extends RuntimeException {

    public RunNotFoundException(UUID runId) {
        super("No reconciliation run with id " + runId);
    }
}
