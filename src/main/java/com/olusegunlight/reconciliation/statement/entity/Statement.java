package com.olusegunlight.reconciliation.statement.entity;

import com.olusegunlight.reconciliation.domain.StatementLine;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "statements")
public class Statement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false, length = 64)
    private String fileHash;

    @Column(nullable = false)
    private long sizeBytes;

    @Column(nullable = false)
    private Instant uploadedAt;

    @Column(nullable = false)
    private int lineCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatementStatus status;

    private String failureReason;

    @OneToMany(mappedBy = "statement", cascade = CascadeType.ALL)
    private List<StatementLineEntity> lines = new ArrayList<>();

    protected Statement() {
    }

    public Statement(String fileName, String fileHash, long sizeBytes, Instant uploadedAt) {
        this.fileName = fileName;
        this.fileHash = fileHash;
        this.sizeBytes = sizeBytes;
        this.uploadedAt = uploadedAt;
        this.status = StatementStatus.COMPLETED;
    }

    public static Statement importing(String fileName, String fileHash, long sizeBytes, Instant uploadedAt) {
        Statement statement = new Statement(fileName, fileHash, sizeBytes, uploadedAt);
        statement.status = StatementStatus.IMPORTING;
        return statement;
    }

    public void completeImport(int lineCount) {
        this.lineCount = lineCount;
        this.status = StatementStatus.COMPLETED;
    }

    public void rejectImport(String reason) {
        this.status = StatementStatus.REJECTED;
        this.failureReason = reason;
    }

    public void failImport(String reason) {
        this.status = StatementStatus.FAILED;
        this.failureReason = reason;
    }

    public void addLine(int lineNumber, StatementLine line) {
        lines.add(new StatementLineEntity(this, lineNumber, line));
        lineCount = lines.size();
    }

    public void restartImport() {
        if (status != StatementStatus.FAILED) {
            throw new IllegalStateException("Only a FAILED import can be restarted, this one is " + status);
        }
        this.status = StatementStatus.IMPORTING;
        this.failureReason = null;
    }

    public UUID getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFileHash() {
        return fileHash;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public int getLineCount() {
        return lineCount;
    }

    public StatementStatus getStatus() {
        return status;
    }

    public String getFailureReason() {
        return failureReason;
    }
}
