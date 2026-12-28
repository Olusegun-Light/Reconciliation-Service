package com.olusegunlight.reconciliation.statement.service;

import com.olusegunlight.reconciliation.archive.service.StatementArchive;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.entity.StatementLineEntity;
import com.olusegunlight.reconciliation.statement.parser.ParsedLine;
import com.olusegunlight.reconciliation.statement.parser.StatementParser;
import com.olusegunlight.reconciliation.statement.repository.StatementLineRepository;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class StatementImportService {

    private final StatementRepository statements;
    private final StatementLineRepository statementLines;
    private final List<StatementParser> parsers;
    private final StatementArchive archive;

    public StatementImportService(StatementRepository statements, List<StatementParser> parsers,
                                  StatementLineRepository statementLines, StatementArchive archive) {
        this.statements = statements;
        this.statementLines = statementLines;
        this.parsers = List.copyOf(parsers);
        this.archive = archive;
    }

    public Statement importFile(String fileName, byte[] content) {
        if (content.length == 0) {
            throw new IllegalArgumentException("The file is empty");
        }
        String hash = FileHashes.sha256Hex(content);

        statements.findByFileHash(hash).ifPresent(existing -> {
            throw new DuplicateStatementException(existing.getId());
        });

        List<ParsedLine> lines = parserFor(content).parse(content);
        archive.archive(fileName, hash, content);
        Statement statement = new Statement(fileName, hash, content.length, Instant.now());
        lines.forEach(parsed -> statement.addLine(parsed.lineNumber(), parsed.line()));

        try {
            return statements.saveAndFlush(statement);
        } catch (DataIntegrityViolationException raceLost) {
            Statement winner = statements.findByFileHash(hash).orElseThrow(() -> raceLost);
            throw new DuplicateStatementException(winner.getId());
        }
    }

    private StatementParser parserFor(byte[] content) {
        return parsers.stream()
                .filter(parser -> parser.supports(content))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported statement file format"));
    }

    public List<Statement> list() {
        return statements.findAllByOrderByUploadedAtDesc();
    }

    public List<StatementLineEntity> lines(UUID statementId) {
        if (!statements.existsById(statementId)) {
            throw new StatementNotFoundException(statementId);
        }
        return statementLines.findByStatementIdOrderByLineNumber(statementId);
    }

    public Statement get(UUID id) {
        return statements.findById(id).orElseThrow(() -> new StatementNotFoundException(id));
    }
}
