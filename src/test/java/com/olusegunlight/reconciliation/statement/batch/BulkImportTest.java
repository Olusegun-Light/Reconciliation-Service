package com.olusegunlight.reconciliation.statement.batch;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.entity.StatementStatus;
import com.olusegunlight.reconciliation.statement.repository.StatementLineRepository;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.beans.factory.annotation.Value;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BulkImportTest {

    private static final String HEADER = "id,value_date,amount,direction,reference,narration\n";

    @Autowired
    BulkImportService bulkImports;

    @Autowired
    StatementRepository statements;

    @Autowired
    StatementLineRepository lines;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MockMvcTester mvc;

    @Value("${recon.imports.inbox}")
    Path inbox;

    @Test
    void theInboxFileIsRemovedOnceTheImportIsDecided() {
        Statement done = finished(importFile(fileWithLines(3, -1)));
        Statement rejected = finished(importFile(fileWithLines(3, 2)));

        assertThat(Files.exists(inbox.resolve(done.getId() + ".csv"))).isFalse();
        assertThat(Files.exists(inbox.resolve(rejected.getId() + ".csv"))).isFalse();
    }

    @Test
    void progressShowsTheStatusAndHowManyLinesAreIn() {
        Statement done = finished(importFile(fileWithLines(7, -1)));

        assertThat(mvc.get().uri("/api/v1/statements/{id}/progress", done.getId()).exchange())
                .bodyJson().extractingPath("$.linesSoFar").isEqualTo(7);
        assertThat(mvc.get().uri("/api/v1/statements/{id}/progress", UUID.randomUUID()).exchange())
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void aLargeFileIsImportedInChunks() {
        Statement statement = finished(importFile(fileWithLines(1_234, -1)));

        assertThat(statement.getStatus()).isEqualTo(StatementStatus.COMPLETED);
        assertThat(statement.getLineCount()).isEqualTo(1_234);
        assertThat(lines.countByStatementId(statement.getId())).isEqualTo(1_234);
        Long commits = jdbc.queryForObject("""
                SELECT s.commit_count FROM batch_step_execution s
                JOIN batch_job_execution_params p ON p.job_execution_id = s.job_execution_id
                WHERE p.parameter_name = 'statementId' AND p.parameter_value = ?
                """, Long.class, statement.getId().toString());
        assertThat(commits).isGreaterThanOrEqualTo(3);
    }

    @Test
    void oneBadLineRejectsTheWholeFileEvenAfterEarlierChunksWereSaved() {
        Statement statement = finished(importFile(fileWithLines(1_234, 900)));

        assertThat(statement.getStatus()).isEqualTo(StatementStatus.REJECTED);
        assertThat(statement.getFailureReason()).startsWith("Line 901:");
        assertThat(lines.countByStatementId(statement.getId())).isZero();
    }

    @Test
    void aRepeatedBankLineIdRejectsTheFile() {
        Statement statement = finished(importFile(HEADER
                + "D1,2027-08-01,10.00,CR,FLW-D1,ONE " + UUID.randomUUID() + "\n"
                + "D1,2027-08-01,20.00,CR,FLW-D2,TWO\n"));

        assertThat(statement.getStatus()).isEqualTo(StatementStatus.REJECTED);
        assertThat(statement.getFailureReason()).contains("more than once");
    }

    @Test
    void theWrongColumnsRejectTheFile() {
        Statement statement = finished(importFile("date,amount," + UUID.randomUUID() + "\n2027-08-01,10.00,x\n"));

        assertThat(statement.getStatus()).isEqualTo(StatementStatus.REJECTED);
        assertThat(statement.getFailureReason()).startsWith("Line 1:");
    }

    @Test
    void aStatementStillImportingCannotBeReconciled() {
        Statement importing = statements.saveAndFlush(
                Statement.importing("busy.csv", "b".repeat(64), 10, Instant.now()));

        assertThat(mvc.post().uri("/api/v1/statements/{id}/reconciliation", importing.getId()).exchange())
                .hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void theBulkEndpointAnswersStraightAwayAndTheImportFinishesInTheBackground() {
        MockMultipartFile file = new MockMultipartFile("file", "big.csv", "text/csv",
                fileWithLines(50, -1).getBytes(StandardCharsets.UTF_8));

        MvcTestResult accepted = mvc.post().uri("/api/v1/statements/bulk").multipart().file(file).exchange();

        assertThat(accepted).hasStatus(HttpStatus.ACCEPTED);
        assertThat(accepted).bodyJson().extractingPath("$.status").isEqualTo("IMPORTING");
        String location = accepted.getResponse().getHeader("Location");
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(mvc.get().uri(location).exchange())
                        .bodyJson().extractingPath("$.status").isEqualTo("COMPLETED"));
    }

    private UUID importFile(String csv) {
        return bulkImports.accept("bulk.csv", new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8))).getId();
    }

    private Statement finished(UUID statementId) {
        await().atMost(Duration.ofSeconds(30)).until(() ->
                statements.findById(statementId).orElseThrow().getStatus() != StatementStatus.IMPORTING);
        return statements.findById(statementId).orElseThrow();
    }

    private static String fileWithLines(int count, int badLine) {
        String run = UUID.randomUUID().toString().substring(0, 8);
        StringBuilder csv = new StringBuilder(HEADER);
        for (int i = 1; i <= count; i++) {
            String amount = i == badLine ? "12.345" : "10.00";
            csv.append("B").append(i).append(",2027-08-01,").append(amount).append(",CR,FLW-").append(run)
                    .append('-').append(i).append(",TRANSFER\n");
        }
        return csv.toString();
    }
}
