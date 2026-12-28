package com.olusegunlight.reconciliation.breaks.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

public final class BreakAgeing {

    private BreakAgeing() {
    }

    public static long daysOpen(Instant openedAt, Instant now, ZoneId zone) {
        LocalDate opened = openedAt.atZone(zone).toLocalDate();
        LocalDate today = now.atZone(zone).toLocalDate();
        return ChronoUnit.DAYS.between(opened, today);
    }
}
