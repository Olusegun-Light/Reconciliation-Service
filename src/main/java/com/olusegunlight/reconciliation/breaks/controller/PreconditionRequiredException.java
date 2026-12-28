package com.olusegunlight.reconciliation.breaks.controller;

public class PreconditionRequiredException extends RuntimeException {

    public PreconditionRequiredException() {
        super("Send an If-Match header with the ETag from your last GET of this break");
    }
}
