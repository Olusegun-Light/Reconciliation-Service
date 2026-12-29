package com.olusegunlight.reconciliation.dashboard.service;

public class DashboardUnavailableException extends RuntimeException {

    public DashboardUnavailableException(Throwable cause) {
        super("The dashboard could not be built: " + cause.getMessage(), cause);
    }
}
