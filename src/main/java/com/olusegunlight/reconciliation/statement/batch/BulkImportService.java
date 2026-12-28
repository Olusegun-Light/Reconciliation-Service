package com.olusegunlight.reconciliation.statement.batch;

import com.olusegunlight.reconciliation.statement.dto.ImportProgressResponse;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.repository.StatementLineRepository;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import com.olusegunlight.reconciliation.statement.service.DuplicateStatementException;
import com.olusegunlight.reconciliation.statement.service.StatementNotFoundException;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class BulkImportService {

    private final StatementRepository statements;
    private final StatementLineRepository lines;
    private final JobOperator jobOperator;
    private final Job statementImportJob;
    private final TaskExecutor taskExecutor;
    private final ImportProperties properties;
    private final Clock clock;

    public BulkImportService(StatementRepository statements, StatementLineRepository lines,
                             JobOperator jobOperator, Job statementImportJob,
                             @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor,
                             ImportProperties properties, Clock clock) {
        this.statements = statements;
        this.lines = lines;
        this.jobOperator = jobOperator;
        this.statementImportJob = statementImportJob;
        this.taskExecutor = taskExecutor;
        this.properties = properties;
        this.clock = clock;
    }

    public ImportProgressResponse progress(UUID statementId) {
        Statement statement = statements.findById(statementId)
                .orElseThrow(() -> new StatementNotFoundException(statementId));
        return new ImportProgressResponse(statement.getStatus(), lines.countByStatementId(statementId),
                statement.getFailureReason());
    }

    public Statement accept(String fileName, InputStream content) {
        Path received = receive(content);
        String hash = received.getFileName().toString();
        statements.findByFileHash(hash).ifPresent(existing -> {
            delete(received);
            throw new DuplicateStatementException(existing.getId());
        });
        Statement statement = statements.saveAndFlush(
                Statement.importing(fileName, hash, size(received), Instant.now(clock)));
        Path file = move(received, statement.getId());
        taskExecutor.execute(() -> run(statement.getId(), file));
        return statement;
    }

    public void run(UUID statementId, Path file) {
        JobParameters parameters = new JobParametersBuilder()
                .addString(StatementImportJobConfig.STATEMENT_ID, statementId.toString())
                .addString(StatementImportJobConfig.FILE, file.toString())
                .toJobParameters();
        try {
            jobOperator.start(statementImportJob, parameters);
        } catch (Exception e) {
            throw new IllegalStateException("Could not start the import of statement " + statementId, e);
        }
    }

    private Path receive(InputStream content) {
        try {
            Files.createDirectories(properties.inbox());
            Path temp = Files.createTempFile(properties.inbox(), "upload-", ".part");
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new DigestInputStream(content, sha256)) {
                Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
            }
            String hash = HexFormat.of().formatHex(sha256.digest());
            return Files.move(temp, temp.resolveSibling(hash), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is not available", impossible);
        }
    }

    private Path move(Path received, UUID statementId) {
        try {
            return Files.move(received, received.resolveSibling(statementId + ".csv"),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static long size(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // best effort: a leftover temp file in the inbox is harmless
        }
    }
}
