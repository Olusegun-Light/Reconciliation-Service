package com.olusegunlight.reconciliation.statement.service;

import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class StatementImportService {

    private final StatementRepository statements;

    public StatementImportService(StatementRepository statements) {
        this.statements = statements;
    }

    public Statement importFile(String fileName, byte[] content) {
        if (content.length == 0) {
            throw new IllegalArgumentException("The file is empty");
        }
        String hash = FileHashes.sha256Hex(content);

        statements.findByFileHash(hash).ifPresent(existing -> {
            throw new DuplicateStatementException(existing.getId());
        });

        try {
            return statements.saveAndFlush(new Statement(fileName, hash, content.length, Instant.now()));
        } catch (DataIntegrityViolationException raceLost) {
            Statement winner = statements.findByFileHash(hash).orElseThrow(() -> raceLost);
            throw new DuplicateStatementException(winner.getId());
        }
    }

    public List<Statement> list() {
        return statements.findAllByOrderByUploadedAtDesc();
    }

    public Statement get(UUID id) {
        return statements.findById(id).orElseThrow(() -> new StatementNotFoundException(id));
    }
}
