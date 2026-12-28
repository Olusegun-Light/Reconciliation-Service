package com.olusegunlight.reconciliation.breaks.service;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class BreakAgeingTest {

    private static final ZoneId LAGOS = ZoneId.of("Africa/Lagos");

    @Test
    void countsCalendarDaysInLagosNotInUtc() {
        Instant justAfterLagosMidnight = Instant.parse("2027-07-01T23:30:00Z");
        Instant sameLagosMorning = Instant.parse("2027-07-02T07:00:00Z");

        assertThat(BreakAgeing.daysOpen(justAfterLagosMidnight, sameLagosMorning, LAGOS)).isZero();
    }

    @Test
    void aBreakFromYesterdayEveningIsOneDayOldThisMorning() {
        Instant yesterdayEvening = Instant.parse("2027-07-01T18:00:00Z");
        Instant thisMorning = Instant.parse("2027-07-02T07:00:00Z");

        assertThat(BreakAgeing.daysOpen(yesterdayEvening, thisMorning, LAGOS)).isEqualTo(1);
    }

    @Test
    void bucketsFollowTheOverdueThreshold() {
        assertThat(AgeBucket.of(0, 7)).isEqualTo(AgeBucket.NEW);
        assertThat(AgeBucket.of(2, 7)).isEqualTo(AgeBucket.NEW);
        assertThat(AgeBucket.of(3, 7)).isEqualTo(AgeBucket.THIS_WEEK);
        assertThat(AgeBucket.of(7, 7)).isEqualTo(AgeBucket.THIS_WEEK);
        assertThat(AgeBucket.of(8, 7)).isEqualTo(AgeBucket.OVERDUE);
    }
}
