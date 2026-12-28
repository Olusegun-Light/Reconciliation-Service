package com.olusegunlight.reconciliation.run.entity;

public class IllegalBreakTransitionException extends RuntimeException {

    public IllegalBreakTransitionException(BreakStatus from, BreakStatus to) {

        super("A break cannot move from " + from + " to " + to);
    }
}
