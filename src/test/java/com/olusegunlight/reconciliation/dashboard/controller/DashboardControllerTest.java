package com.olusegunlight.reconciliation.dashboard.controller;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.ledger.partition.LedgerPartitionMaintenance;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.task.TaskExecutor;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DashboardControllerTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    StatementRepository statements;

    @Autowired
    LedgerPartitionMaintenance partitions;

    @Autowired
    @Qualifier("applicationTaskExecutor")
    TaskExecutor executor;

    @Test
    void theDashboardGathersEveryFigureInOneResponse() {
        MvcTestResult result = mvc.get().uri("/api/v1/dashboard").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.statements").isEqualTo((int) statements.count());
        assertThat(result).bodyJson().extractingPath("$.ledgerPartitions").isEqualTo(partitions.partitions().size());
        assertThat(result).bodyJson().extractingPath("$.openBreaks.OVERDUE").isNotNull();
        assertThat(result).bodyJson().hasPath("$.unclaimedLedgerLines");
    }

    @Test
    void springsTaskExecutorRunsWorkOnVirtualThreads() {
        boolean virtual = CompletableFuture.supplyAsync(() -> Thread.currentThread().isVirtual(), executor).join();

        assertThat(virtual).isTrue();
    }
}
