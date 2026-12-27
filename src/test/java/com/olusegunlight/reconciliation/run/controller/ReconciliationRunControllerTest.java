package com.olusegunlight.reconciliation.run.controller;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.ledger.event.SettlementMovement;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import com.olusegunlight.reconciliation.ledger.service.LedgerLineRecorder;
import com.olusegunlight.reconciliation.run.repository.BreakRepository;
import com.olusegunlight.reconciliation.run.repository.ReconciliationRunRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReconciliationRunControllerTest {

    private static final LocalDate DAY = LocalDate.of(2027, 3, 10);
    private static final String HEADER = "id,value_date,amount,direction,reference,narration\n";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    LedgerLineRecorder recorder;

    @Autowired
    LedgerLineRepository ledgerLines;

    @Autowired
    ReconciliationRunRepository runs;

    @Autowired
    BreakRepository breaks;

    @AfterEach
    void cleanUp() {
        breaks.deleteAll();
        ledgerLines.deleteAll();
        runs.deleteAll();
    }

    @Test
    void aRunStoresOneBreakPerProblemAndClaimsTheLedgerLinesItUsed() {
        ledger("R1", DAY, 500_000, Flow.IN, "FLW-R1");
        ledger("R2", DAY, 25_000, Flow.IN, "FLW-R2");
        ledger("R4", DAY.plusDays(1), 90_000, Flow.IN, "FLW-R4");
        ledger("R5", DAY.plusDays(2), 40_000, Flow.IN, "FLW-R5");
        String statementId = upload("march-run.csv", HEADER
                + "S1,2027-03-10,5000.00,CR,FLW-R1,TRF ADA\n"
                + "S2,2027-03-10,300.00,CR,FLW-R2,TRF OBI\n"
                + "S3,2027-03-11,75.00,DR,,BANK CHARGE\n");

        MvcTestResult run = reconcile(statementId);

        assertThat(run).hasStatus(HttpStatus.CREATED);
        assertThat(run).bodyJson().extractingPath("$.matched").isEqualTo(1);
        assertThat(run).bodyJson().extractingPath("$.breaks").isEqualTo(3);
        String runId = idOf(run);
        MvcTestResult found = mvc.get().uri("/api/v1/runs/{id}/breaks", runId).exchange();
        assertThat(found).bodyJson().extractingPath("$[*].kind").asArray()
                .containsExactly("AMOUNT_MISMATCH", "ONLY_IN_BANK", "ONLY_IN_LEDGER");
        assertThat(found).bodyJson().extractingPath("$[0].amountDifferenceMinor").isEqualTo(5_000);
        assertThat(found).bodyJson().extractingPath("$[2].ledgerEntryId").isEqualTo("R4");
        assertThat(ledgerLines.findByEntryId("R5")).hasValueSatisfying(
                line -> assertThat(line.getClaimedByRunId()).isNull());
    }

    @Test
    void aClaimedLedgerLineIsNotMatchedAgainByALaterStatement() {
        ledger("R1", DAY, 500_000, Flow.IN, "FLW-R1");
        reconcile(upload("first.csv", HEADER + "S1,2027-03-10,5000.00,CR,FLW-R1,FIRST\n"));

        MvcTestResult second = reconcile(upload("second.csv", HEADER + "S9,2027-03-10,5000.00,CR,FLW-R1,AGAIN\n"));

        assertThat(second).bodyJson().extractingPath("$.matched").isEqualTo(0);
        assertThat(second).bodyJson().extractingPath("$.breaks").isEqualTo(1);
    }

    @Test
    void aStatementCanOnlyBeReconciledOnce() {
        String statementId = upload("once.csv", HEADER + "S1,2027-03-10,10.00,CR,FLW-ONCE,ONCE\n");
        reconcile(statementId);

        assertThat(reconcile(statementId)).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void anUnknownStatementIsNotFound() {
        assertThat(reconcile("00000000-0000-0000-0000-000000000000")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void breaksCanBeFilteredByKindAndTheRunShowsABreakdown() {
        ledger("R4", DAY, 90_000, Flow.IN, "FLW-R4");
        String runId = idOf(reconcile(upload("filter.csv", HEADER
                + "S1,2027-03-10,10.00,CR,FLW-X1,ONE\n"
                + "S2,2027-03-10,20.00,CR,FLW-X2,TWO\n")));

        MvcTestResult onlyBank = mvc.get().uri("/api/v1/runs/{id}/breaks?kind=ONLY_IN_BANK", runId).exchange();
        MvcTestResult summary = mvc.get().uri("/api/v1/runs/{id}", runId).exchange();

        assertThat(onlyBank).bodyJson().extractingPath("$.length()").isEqualTo(2);
        assertThat(summary).bodyJson().extractingPath("$.breakdown.ONLY_IN_BANK").isEqualTo(2);
        assertThat(summary).bodyJson().extractingPath("$.breakdown.ONLY_IN_LEDGER").isEqualTo(1);
    }

    @Test
    void anUnknownKindIsABadRequest() {
        String runId = idOf(reconcile(upload("kind.csv", HEADER + "S1,2027-03-10,10.00,CR,FLW-K,K\n")));

        assertThat(mvc.get().uri("/api/v1/runs/{id}/breaks?kind=NOPE", runId).exchange())
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    private void ledger(String entryId, LocalDate postedOn, long amountMinor, Flow flow, String reference) {
        recorder.record(new SettlementMovement(entryId, postedOn, amountMinor, "NGN", flow, reference));
    }

    private String upload(String fileName, String csv) {
        MockMultipartFile file = new MockMultipartFile("file", fileName, "text/csv",
                csv.getBytes(StandardCharsets.UTF_8));
        MvcTestResult result = mvc.post().uri("/api/v1/statements").multipart().file(file).exchange();
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return idOf(result);
    }

    private static String idOf(MvcTestResult result) {
        return JsonMapper.builder().build().readTree(result.getResponse().getContentAsByteArray()).get("id").asString();
    }

    private MvcTestResult reconcile(String statementId) {
        return mvc.post().uri("/api/v1/statements/{id}/reconciliation", statementId).exchange();
    }
}
