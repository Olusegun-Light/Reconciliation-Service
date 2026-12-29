package com.olusegunlight.reconciliation.statement.service;

import com.olusegunlight.reconciliation.statement.dto.StatementTotalsResponse;
import com.olusegunlight.reconciliation.statement.repository.StatementTotalsQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@Service
public class StatementTotalsService {

    private final StatementImportService statements;
    private final StatementTotalsQuery totals;
    private final TaskExecutor executor;

    public StatementTotalsService(StatementImportService statements, StatementTotalsQuery totals,
                                  @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.statements = statements;
        this.totals = totals;
        this.executor = executor;
    }

    public List<StatementTotalsResponse> totalsFor(List<UUID> ids) {
        List<CompletableFuture<StatementTotalsResponse>> futures = ids.stream()
                .map(id -> CompletableFuture.supplyAsync(() -> totalsFor(id), executor))
                .toList();
        try {
            return futures.stream().map(CompletableFuture::join).toList();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw e;
        }
    }

    private StatementTotalsResponse totalsFor(UUID id) {
        statements.get(id);
        return new StatementTotalsResponse(id, totals.totalsFor(id));
    }
}
