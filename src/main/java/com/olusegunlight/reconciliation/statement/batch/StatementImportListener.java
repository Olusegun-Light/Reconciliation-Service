package com.olusegunlight.reconciliation.statement.batch;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class StatementImportListener implements JobExecutionListener {

    private final StatementImportOutcome outcome;

    public StatementImportListener(StatementImportOutcome outcome) {
        this.outcome = outcome;
    }

    @Override
    public void afterJob(JobExecution execution) {
        String id = execution.getJobParameters().getString(StatementImportJobConfig.STATEMENT_ID);
        UUID statementId = UUID.fromString(id);
        if (execution.getStatus() == BatchStatus.COMPLETED) {
            outcome.completed(statementId);
            return;
        }
        Throwable cause = execution.getAllFailureExceptions().stream().findFirst().orElse(null);
        String badData = badDataMessage(cause);
        if (badData != null) {
            outcome.rejected(statementId, badData);
        } else {
            outcome.failed(statementId, cause == null ? "Unknown failure" : cause.getMessage());
        }
    }

    private static String badDataMessage(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof InvalidStatementLineException) {
                return t.getMessage();
            }
            if (t instanceof FlatFileParseException parse) {
                return "Line " + parse.getLineNumber() + ": not valid CSV";
            }
            if (t instanceof DuplicateKeyException) {
                return "A bank line id appears more than once in the file";
            }
        }
        return null;
    }
}
