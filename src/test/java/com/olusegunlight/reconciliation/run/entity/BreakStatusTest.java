package com.olusegunlight.reconciliation.run.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BreakStatusTest {

    @Test
    void anOpenBreakCanOnlyBePickedUp() {
        assertThat(BreakStatus.OPEN.canMoveTo(BreakStatus.INVESTIGATING)).isTrue();
        assertThat(BreakStatus.OPEN.canMoveTo(BreakStatus.RESOLVED)).isFalse();
    }

    @Test
    void anInvestigationEndsResolvedOrGoesBackToOpen() {
        assertThat(BreakStatus.INVESTIGATING.canMoveTo(BreakStatus.RESOLVED)).isTrue();
        assertThat(BreakStatus.INVESTIGATING.canMoveTo(BreakStatus.OPEN)).isTrue();
    }

    @Test
    void resolvedIsFinal() {
        for (BreakStatus next : BreakStatus.values()) {
            assertThat(BreakStatus.RESOLVED.canMoveTo(next)).isFalse();
        }
    }
}
