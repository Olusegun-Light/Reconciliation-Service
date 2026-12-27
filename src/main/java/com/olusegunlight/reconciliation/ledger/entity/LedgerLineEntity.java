package com.olusegunlight.reconciliation.ledger.entity;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.ledger.event.SettlementMovement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "ledger_lines")
public class LedgerLineEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String entryId;

    @Column(nullable = false)
    private LocalDate postedOn;

    @Column(nullable = false)
    private long amountMinor;

    @Column(nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Flow flow;

    private String reference;

    @Column(nullable = false)
    private Instant receivedAt;

    private UUID claimedByRunId;

    protected LedgerLineEntity() {
    }

    public LedgerLineEntity(SettlementMovement movement, Instant receivedAt) {
        this.entryId = movement.entryId();
        this.postedOn = movement.postedOn();
        this.amountMinor = movement.amountMinor();
        this.currency = movement.currency();
        this.flow = movement.flow();
        this.reference = movement.reference();
        this.receivedAt = receivedAt;
    }

    public void claimFor(UUID runId) {
        this.claimedByRunId = runId;
    }

    public UUID getId() {
        return id;
    }

    public String getEntryId() {
        return entryId;
    }

    public LocalDate getPostedOn() {
        return postedOn;
    }

    public long getAmountMinor() {
        return amountMinor;
    }

    public String getCurrency() {
        return currency;
    }

    public Flow getFlow() {
        return flow;
    }

    public String getReference() {
        return reference;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public UUID getClaimedByRunId() {
        return claimedByRunId;
    }
}
