package com.olusegunlight.reconciliation.breaks.service;

import java.util.UUID;

public class BreakNotFoundException extends RuntimeException {

    public BreakNotFoundException(UUID id) {
        super("No break with id " + id);
    }
}

