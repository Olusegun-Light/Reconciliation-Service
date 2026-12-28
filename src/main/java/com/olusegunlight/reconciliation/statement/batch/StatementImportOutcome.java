package com.olusegunlight.reconciliation.statement.batch;

import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.repository.StatementLineRepository;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class StatementImportOutcome {

    private final StatementRepository statements;
    private final StatementLineRepository lines;
    private final JdbcTemplate jdbc;

    public StatementImportOutcome(StatementRepository statements, StatementLineRepository lines, JdbcTemplate jdbc) {
        this.statements = statements;
        this.lines = lines;
        this.jdbc = jdbc;
    }

    @Transactional
    public void completed(UUID statementId) {
        Statement statement = statements.findById(statementId).orElseThrow();
        long count = lines.countByStatementId(statementId);
        if (count == 0) {
            statement.rejectImport("The file has no statement lines");
            return;
        }
        statement.completeImport(Math.toIntExact(count));
    }

    @Transactional
    public void rejected(UUID statementId, String reason) {
        jdbc.update("DELETE FROM statement_lines WHERE statement_id = ?", statementId);
        statements.findById(statementId).orElseThrow().rejectImport(reason);
    }

    @Transactional
    public void failed(UUID statementId, String reason) {
        statements.findById(statementId).orElseThrow().failImport(reason);
    }
}
