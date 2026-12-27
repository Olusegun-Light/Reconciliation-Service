package com.olusegunlight.reconciliation.ledger.controller;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.ledger.event.SettlementMovement;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import com.olusegunlight.reconciliation.ledger.service.LedgerLineRecorder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LedgerLineControllerTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 26);

    @Autowired
    MockMvcTester mvc;

    @Autowired
    LedgerLineRecorder recorder;

    @Autowired
    LedgerLineRepository lines;

    @BeforeEach
    void seed() {
        lines.deleteAll();
        recorder.record(new SettlementMovement("C-2", DAY.plusDays(1), 200, "NGN", Flow.IN, "FLW-2"));
        recorder.record(new SettlementMovement("C-1", DAY, 100, "NGN", Flow.OUT, null));
        recorder.record(new SettlementMovement("C-3", DAY.plusDays(5), 300, "NGN", Flow.IN, "FLW-3"));
    }

    @Test
    void returnsTheLinesInTheDateRangeOldestFirst() {
        MvcTestResult result = mvc.get().uri("/api/v1/ledger-lines?from=2026-12-26&to=2026-12-27").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$[*].entryId").asArray().containsExactly("C-1", "C-2");
    }

    @Test
    void aBackwardsRangeIsABadRequest() {
        assertThat(mvc.get().uri("/api/v1/ledger-lines?from=2026-12-27&to=2026-12-26").exchange())
                .hasStatus(HttpStatus.BAD_REQUEST);
    }
}
