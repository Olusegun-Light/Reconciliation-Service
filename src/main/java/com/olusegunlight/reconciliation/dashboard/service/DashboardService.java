package com.olusegunlight.reconciliation.dashboard.service;

import com.olusegunlight.reconciliation.breaks.service.AgeBucket;
import com.olusegunlight.reconciliation.breaks.service.BreakReportService;
import com.olusegunlight.reconciliation.dashboard.dto.DashboardResponse;
import com.olusegunlight.reconciliation.ledger.partition.LedgerPartitionMaintenance;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

@Service
public class DashboardService {

    private static final long TIMEOUT_SECONDS = 5;

    private final StatementRepository statements;
    private final BreakReportService breakReports;
    private final LedgerLineRepository ledgerLines;
    private final LedgerPartitionMaintenance partitions;
    private final TaskExecutor executor;

    public DashboardService(StatementRepository statements, BreakReportService breakReports,
                            LedgerLineRepository ledgerLines, LedgerPartitionMaintenance partitions,
                            @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.statements = statements;
        this.breakReports = breakReports;
        this.ledgerLines = ledgerLines;
        this.partitions = partitions;
        this.executor = executor;
    }

    public DashboardResponse snapshot() {
        CompletableFuture<Long> statementCount =
                CompletableFuture.supplyAsync(statements::count, executor);
        CompletableFuture<Map<AgeBucket, Long>> openBreaks =
                CompletableFuture.supplyAsync(breakReports::summary, executor);
        CompletableFuture<Long> unclaimed =
                CompletableFuture.supplyAsync(ledgerLines::countByClaimedByRunIdIsNull, executor);
        CompletableFuture<Integer> partitionCount =
                CompletableFuture.supplyAsync(() -> partitions.partitions().size(), executor);

        try {
            CompletableFuture.allOf(statementCount, openBreaks, unclaimed, partitionCount)
                    .orTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .join();
        } catch (CompletionException e) {
            throw new DashboardUnavailableException(e.getCause());
        }

        return new DashboardResponse(statementCount.join(), openBreaks.join(), unclaimed.join(),
                partitionCount.join());
    }
}
