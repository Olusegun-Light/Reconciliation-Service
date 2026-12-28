package com.olusegunlight.reconciliation.breaks.service;

public class NotAssigneeException extends RuntimeException {

    public NotAssigneeException(String operator, String assignee) {
        super(operator + " cannot release a break assigned to " + assignee);
    }
}
