package com.olusegunlight.reconciliation.run.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_runs")
public class ReconciliationRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID statementId;

    @Column(nullable = false)
    private Instant startedAt;

    @Column(nullable = false)
    private int matchedCount;

    @Column(nullable = false)
    private int breakCount;

    protected ReconciliationRun() {
    }

    public ReconciliationRun(UUID statementId, Instant startedAt) {
        this.statementId = statementId;
        this.startedAt = startedAt;
    }

    public void recordTotals(int matched, int breaks) {
        this.matchedCount = matched;
        this.breakCount = breaks;
    }

    public UUID getId() {
        return id;
    }

    public UUID getStatementId() {
        return statementId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public int getMatchedCount() {
        return matchedCount;
    }

    public int getBreakCount() {
        return breakCount;
    }
}
