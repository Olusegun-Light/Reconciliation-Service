package com.olusegunlight.reconciliation.breaks.service;

public enum AgeBucket {
    NEW,
    THIS_WEEK,
    OVERDUE;

    public static AgeBucket of(long daysOpen, int agedAfterDays) {
        if (daysOpen > agedAfterDays) {
            return OVERDUE;
        }
        return daysOpen <= 2 ? NEW : THIS_WEEK;
    }
}
