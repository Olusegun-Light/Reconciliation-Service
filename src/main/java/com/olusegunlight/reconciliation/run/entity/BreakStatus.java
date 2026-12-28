package com.olusegunlight.reconciliation.run.entity;

public enum BreakStatus {
    OPEN,
    INVESTIGATING,
    RESOLVED;

    public boolean canMoveTo(BreakStatus next) {
        return switch (this) {
            case OPEN -> next == INVESTIGATING;
            case INVESTIGATING -> next == OPEN || next == RESOLVED;
            case RESOLVED -> false;
        };
    }
}
