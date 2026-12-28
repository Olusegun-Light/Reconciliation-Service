package com.olusegunlight.reconciliation.run.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "breaks")
public class Break {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID runId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BreakKind kind;

    private UUID statementLineId;

    private String ledgerEntryId;

    private Long amountDifferenceMinor;

    private Integer daysApart;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BreakStatus status;

    @Column(nullable = false)
    private Instant openedAt;

    private String assignedTo;

    private String resolution;

    private String resolvedBy;

    private Instant resolvedAt;

    @Version
    private long version;

    private Instant agedAlertedAt;

    protected Break() {
    }

    private Break(UUID runId, BreakKind kind, UUID statementLineId, String ledgerEntryId,
                  Long amountDifferenceMinor, Integer daysApart, Instant openedAt) {
        this.runId = runId;
        this.kind = kind;
        this.statementLineId = statementLineId;
        this.ledgerEntryId = ledgerEntryId;
        this.amountDifferenceMinor = amountDifferenceMinor;
        this.daysApart = daysApart;
        this.status = BreakStatus.OPEN;
        this.openedAt = openedAt;
    }

    public static Break amountMismatch(UUID runId, UUID statementLineId, String ledgerEntryId, long difference,
                                       Instant now) {
        return new Break(runId, BreakKind.AMOUNT_MISMATCH, statementLineId, ledgerEntryId, difference, null, now);
    }

    public static Break dateMismatch(UUID runId, UUID statementLineId, String ledgerEntryId, int daysApart,
                                     Instant now) {
        return new Break(runId, BreakKind.DATE_MISMATCH, statementLineId, ledgerEntryId, null, daysApart, now);
    }

    public static Break onlyInBank(UUID runId, UUID statementLineId, Instant now) {
        return new Break(runId, BreakKind.ONLY_IN_BANK, statementLineId, null, null, null, now);
    }

    public static Break onlyInLedger(UUID runId, String ledgerEntryId, Instant now) {
        return new Break(runId, BreakKind.ONLY_IN_LEDGER, null, ledgerEntryId, null, null, now);
    }

    public void startInvestigating(String operator) {
        moveTo(BreakStatus.INVESTIGATING);
        this.assignedTo = operator;
    }

    public void markAgedAlerted(Instant now) {
        this.agedAlertedAt = now;
    }

    public void release() {
        moveTo(BreakStatus.OPEN);
        this.assignedTo = null;
    }

    public void resolve(String operator, String resolution, Instant now) {
        moveTo(BreakStatus.RESOLVED);
        this.resolution = resolution;
        this.resolvedBy = operator;
        this.resolvedAt = now;
    }

    private void moveTo(BreakStatus next) {
        if (!status.canMoveTo(next)) {
            throw new IllegalBreakTransitionException(status, next);
        }
        this.status = next;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRunId() {
        return runId;
    }

    public BreakKind getKind() {
        return kind;
    }

    public UUID getStatementLineId() {
        return statementLineId;
    }

    public String getLedgerEntryId() {
        return ledgerEntryId;
    }

    public Long getAmountDifferenceMinor() {
        return amountDifferenceMinor;
    }

    public Integer getDaysApart() {
        return daysApart;
    }

    public BreakStatus getStatus() {
        return status;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public String getAssignedTo() {
        return assignedTo;
    }

    public String getResolution() {
        return resolution;
    }

    public String getResolvedBy() {
        return resolvedBy;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public long getVersion() {
        return version;
    }

    public Instant getAgedAlertedAt() {
        return agedAlertedAt;
    }
}
