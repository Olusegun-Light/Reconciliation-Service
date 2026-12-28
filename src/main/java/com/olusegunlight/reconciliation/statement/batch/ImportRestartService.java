package com.olusegunlight.reconciliation.statement.batch;

import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.entity.StatementStatus;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import com.olusegunlight.reconciliation.statement.service.StatementNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ImportRestartService {

    private static final Logger log = LoggerFactory.getLogger(ImportRestartService.class);

    private final StatementRepository statements;
    private final JobRepository jobRepository;
    private final JobOperator jobOperator;
    private final TaskExecutor taskExecutor;

    public ImportRestartService(StatementRepository statements, JobRepository jobRepository, JobOperator jobOperator,
                                @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor) {
        this.statements = statements;
        this.jobRepository = jobRepository;
        this.jobOperator = jobOperator;
        this.taskExecutor = taskExecutor;
    }

    public Statement restart(UUID statementId) {
        Statement statement = statements.findById(statementId)
                .orElseThrow(() -> new StatementNotFoundException(statementId));
        if (statement.getStatus() != StatementStatus.FAILED) {
            throw new ImportNotRestartableException(statementId, statement.getStatus());
        }
        JobExecution last = jobRepository.getLastJobExecution(StatementImportJobConfig.JOB_NAME,
                StatementImportJobConfig.identifyingParametersFor(statementId));
        if (last == null) {
            throw new IllegalStateException("No import run found for statement " + statementId);
        }

        statement.restartImport();
        Statement restarting = statements.saveAndFlush(statement);
        taskExecutor.execute(() -> restartRun(last));
        return restarting;
    }

    private void restartRun(JobExecution failed) {
        try {
            jobOperator.restart(failed);
        } catch (Exception e) {
            log.error("Could not restart import run {}", failed.getId(), e);
        }
    }
}
