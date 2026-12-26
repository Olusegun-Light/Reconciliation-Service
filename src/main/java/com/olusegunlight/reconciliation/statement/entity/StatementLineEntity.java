package com.olusegunlight.reconciliation.statement.entity;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.domain.StatementLine;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "statement_lines")
public class StatementLineEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "statement_id")
    private Statement statement;

    @Column(nullable = false)
    private int lineNumber;

    @Column(nullable = false)
    private String bankLineId;

    @Column(nullable = false)
    private LocalDate valueDate;

    @Column(nullable = false)
    private long amountMinor;

    @Column(nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Flow flow;

    @Column(nullable = false)
    private String reference;

    @Column(nullable = false)
    private String narration;

    protected StatementLineEntity() {
    }

    StatementLineEntity(Statement statement, int lineNumber, StatementLine line) {
        this.statement = statement;
        this.lineNumber = lineNumber;
        this.bankLineId = line.id();
        this.valueDate = line.valueDate();
        this.amountMinor = line.amount().minor();
        this.currency = line.amount().currency();
        this.flow = line.flow();
        this.reference = line.reference();
        this.narration = line.narration();
    }

    public UUID getId() {
        return id;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getBankLineId() {
        return bankLineId;
    }

    public LocalDate getValueDate() {
        return valueDate;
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

    public String getNarration() {
        return narration;
    }
}
