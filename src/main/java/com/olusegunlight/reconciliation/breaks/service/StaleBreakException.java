package com.olusegunlight.reconciliation.breaks.service;

public class StaleBreakException extends RuntimeException {

    public StaleBreakException(long expected, long actual) {
        super("The break changed since you loaded it (you had version " + expected + ", it is now " + actual + ")");
    }
}
