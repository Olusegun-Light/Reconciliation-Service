package com.olusegunlight.reconciliation.breaks.controller;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.breaks.repository.BreakNoteRepository;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import com.olusegunlight.reconciliation.run.repository.BreakRepository;
import com.olusegunlight.reconciliation.run.repository.ReconciliationRunRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BreakControllerTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    BreakNoteRepository notes;

    @Autowired
    BreakRepository breaks;

    @Autowired
    LedgerLineRepository ledgerLines;

    @Autowired
    ReconciliationRunRepository runs;

    private String breakId;

    @BeforeEach
    void createOneOpenBreak() {
        String csv = "id,value_date,amount,direction,reference,narration\n"
                + "S1,2027-06-01,75.00,DR,,BANK CHARGE " + UUID.randomUUID() + "\n";
        MockMultipartFile file = new MockMultipartFile("file", "charge.csv", "text/csv",
                csv.getBytes(StandardCharsets.UTF_8));
        String statementId = idOf(mvc.post().uri("/api/v1/statements").multipart().file(file).exchange());
        String runId = idOf(mvc.post().uri("/api/v1/statements/{id}/reconciliation", statementId).exchange());
        breakId = breaks.findByRunIdOrderByKindAscOpenedAtAsc(UUID.fromString(runId)).getFirst().getId().toString();
    }

    @AfterEach
    void cleanUp() {
        notes.deleteAll();
        breaks.deleteAll();
        ledgerLines.deleteAll();
        runs.deleteAll();
    }

    @Test
    void aNewBreakIsOpenAndCarriesItsVersionAsAnETag() {
        MvcTestResult result = mvc.get().uri("/api/v1/breaks/{id}", breakId).exchange();

        assertThat(result).hasStatusOk().hasHeader("ETag", "\"0\"");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("OPEN");
    }

    @Test
    void aBreakIsInvestigatedNotedAndResolved() {
        MvcTestResult picked = investigate("\"0\"", "ada");
        assertThat(picked).hasStatusOk().hasHeader("ETag", "\"1\"");
        assertThat(picked).bodyJson().extractingPath("$.assignedTo").isEqualTo("ada");

        assertThat(mvc.post().uri("/api/v1/breaks/{id}/notes", breakId)
                .header("X-Operator", "ada")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"body": "Monthly SMS fee, not yet booked in the ledger"}
                        """))
                .hasStatus(HttpStatus.CREATED);

        MvcTestResult resolved = resolve("\"1\"", "ada", "Booked the fee in the ledger");
        assertThat(resolved).hasStatusOk().hasHeader("ETag", "\"2\"");
        assertThat(resolved).bodyJson().extractingPath("$.status").isEqualTo("RESOLVED");
        assertThat(resolved).bodyJson().extractingPath("$.resolvedBy").isEqualTo("ada");
        assertThat(resolved).bodyJson().extractingPath("$.notes[0].author").isEqualTo("ada");
    }

    @Test
    void actingOnAnOldVersionIsRefused() {
        investigate("\"0\"", "ada");

        assertThat(resolve("\"0\"", "obi", "I fixed it too")).hasStatus(HttpStatus.PRECONDITION_FAILED);
    }

    @Test
    void aChangeWithoutIfMatchIsRefused() {
        assertThat(mvc.post().uri("/api/v1/breaks/{id}/investigation", breakId)
                .header("X-Operator", "ada")
                .exchange())
                .hasStatus(HttpStatus.PRECONDITION_REQUIRED);
    }

    @Test
    void anOpenBreakCannotBeResolvedWithoutAnInvestigation() {
        assertThat(resolve("\"0\"", "ada", "Skipping ahead")).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void aResolutionNeedsAReasonAndAnOperator() {
        investigate("\"0\"", "ada");

        assertThat(resolve("\"1\"", "ada", " ")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(resolve("\"1\"", " ", "Booked the fee")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void onlyTheAssigneeCanHandABreakBack() {
        investigate("\"0\"", "ada");

        assertThat(release("\"1\"", "obi")).hasStatus(HttpStatus.FORBIDDEN);

        MvcTestResult released = release("\"1\"", "ada");
        assertThat(released).hasStatusOk().hasHeader("ETag", "\"2\"");
        assertThat(released).bodyJson().extractingPath("$.status").isEqualTo("OPEN");
        assertThat(released).bodyJson().extractingPath("$.assignedTo").isNull();
    }

    @Test
    void breaksCanBeFoundByStatusAndAssignee() {
        investigate("\"0\"", "ada");

        assertThat(mvc.get().uri("/api/v1/breaks?status=INVESTIGATING&assignedTo=ada").exchange())
                .bodyJson().extractingPath("$[*].id").asArray().containsExactly(breakId);
        assertThat(mvc.get().uri("/api/v1/breaks?status=INVESTIGATING&assignedTo=obi").exchange())
                .bodyJson().extractingPath("$.length()").isEqualTo(0);
    }

    private MvcTestResult release(String ifMatch, String operator) {
        return mvc.post().uri("/api/v1/breaks/{id}/release", breakId)
                .header("If-Match", ifMatch)
                .header("X-Operator", operator)
                .exchange();
    }

    private MvcTestResult investigate(String ifMatch, String operator) {
        return mvc.post().uri("/api/v1/breaks/{id}/investigation", breakId)
                .header("If-Match", ifMatch)
                .header("X-Operator", operator)
                .exchange();
    }

    private MvcTestResult resolve(String ifMatch, String operator, String resolution) {
        return mvc.post().uri("/api/v1/breaks/{id}/resolution", breakId)
                .header("If-Match", ifMatch)
                .header("X-Operator", operator)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"resolution": "%s"}
                        """.formatted(resolution))
                .exchange();
    }

    private static String idOf(MvcTestResult result) {
        return JsonMapper.builder().build().readTree(result.getResponse().getContentAsByteArray()).get("id").asString();
    }
}
