package com.olusegunlight.reconciliation.statement.batch;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.entity.StatementStatus;
import com.olusegunlight.reconciliation.statement.repository.StatementLineRepository;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ImportRestartTest {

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

    @BeforeEach
    void installOutageSwitch() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS test_outage (bank_line_id VARCHAR(100) PRIMARY KEY)");
        jdbc.execute("""
                CREATE OR REPLACE FUNCTION test_simulate_outage() RETURNS trigger AS $$
                BEGIN
                    IF EXISTS (SELECT 1 FROM test_outage WHERE bank_line_id = NEW.bank_line_id) THEN
                        RAISE EXCEPTION 'simulated database outage';
                    END IF;
                    RETURN NEW;
                END;
                $$ LANGUAGE plpgsql
                """);
        jdbc.execute("DROP TRIGGER IF EXISTS test_outage_trigger ON statement_lines");
        jdbc.execute("""
                CREATE TRIGGER test_outage_trigger BEFORE INSERT ON statement_lines
                FOR EACH ROW EXECUTE FUNCTION test_simulate_outage()
                """);
    }

    @AfterEach
    void removeOutageSwitch() {
        jdbc.execute("DROP TRIGGER IF EXISTS test_outage_trigger ON statement_lines");
        jdbc.execute("DROP TABLE IF EXISTS test_outage");
    }

    @Test
    void aFailedImportRestartsFromTheLastCommitAndEndsWithEveryLineOnce() {
        String run = UUID.randomUUID().toString().substring(0, 8);
        jdbc.update("INSERT INTO test_outage VALUES (?)", run + "-700");

        UUID statementId = importFile(fileWithLines(run, 1_234));
        Statement failed = finished(statementId);
        assertThat(failed.getStatus()).isEqualTo(StatementStatus.FAILED);
        assertThat(lines.countByStatementId(statementId)).isEqualTo(500);

        jdbc.update("DELETE FROM test_outage");
        assertThat(mvc.post().uri("/api/v1/statements/{id}/import/restart", statementId).exchange())
                .hasStatus(HttpStatus.ACCEPTED);

        Statement completed = finished(statementId);
        assertThat(completed.getStatus()).isEqualTo(StatementStatus.COMPLETED);
        assertThat(completed.getLineCount()).isEqualTo(1_234);
        assertThat(jdbc.queryForObject("SELECT count(DISTINCT line_number) FROM statement_lines WHERE statement_id = ?",
                Long.class, statementId)).isEqualTo(1_234);
        List<Long> readCounts = jdbc.queryForList("""
                SELECT s.read_count FROM batch_step_execution s
                JOIN batch_job_execution_params p ON p.job_execution_id = s.job_execution_id
                WHERE p.parameter_name = 'statementId' AND p.parameter_value = ?
                ORDER BY s.step_execution_id
                """, Long.class, statementId.toString());
        assertThat(readCounts).hasSize(2);
        assertThat(readCounts.get(1)).isEqualTo(734);
    }

    @Test
    void onlyAFailedImportCanBeRestarted() {
        UUID statementId = importFile(fileWithLines(UUID.randomUUID().toString().substring(0, 8), 3));
        finished(statementId);

        assertThat(mvc.post().uri("/api/v1/statements/{id}/import/restart", statementId).exchange())
                .hasStatus(HttpStatus.CONFLICT);
        assertThat(mvc.post().uri("/api/v1/statements/{id}/import/restart", UUID.randomUUID()).exchange())
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void theRunHistoryShowsTheFailureAndTheRestart() {
        String run = UUID.randomUUID().toString().substring(0, 8);
        jdbc.update("INSERT INTO test_outage VALUES (?)", run + "-700");
        UUID statementId = importFile(fileWithLines(run, 1_234));
        finished(statementId);
        jdbc.update("DELETE FROM test_outage");
        mvc.post().uri("/api/v1/statements/{id}/import/restart", statementId).exchange();
        finished(statementId);

        assertThat(mvc.get().uri("/api/v1/statements/{id}/import/runs", statementId).exchange())
                .bodyJson().extractingPath("$[*].status").asArray().containsExactly("FAILED", "COMPLETED");
        assertThat(mvc.get().uri("/api/v1/statements/{id}/import/runs", statementId).exchange())
                .bodyJson().extractingPath("$[1].linesRead").isEqualTo(734);
    }

    @Test
    void aFailedImportCanBeAbandonedInsteadOfRestarted() {
        String run = UUID.randomUUID().toString().substring(0, 8);
        jdbc.update("INSERT INTO test_outage VALUES (?)", run + "-700");
        UUID statementId = importFile(fileWithLines(run, 1_234));
        finished(statementId);

        assertThat(mvc.post().uri("/api/v1/statements/{id}/import/abandon", statementId).exchange())
                .bodyJson().extractingPath("$.status").isEqualTo("REJECTED");
        assertThat(lines.countByStatementId(statementId)).isZero();
        assertThat(mvc.post().uri("/api/v1/statements/{id}/import/restart", statementId).exchange())
                .hasStatus(HttpStatus.CONFLICT);
    }

    private UUID importFile(String csv) {
        return bulkImports.accept("restart.csv", new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)))
                .getId();
    }

    private Statement finished(UUID statementId) {
        await().atMost(Duration.ofSeconds(30)).until(() ->
                statements.findById(statementId).orElseThrow().getStatus() != StatementStatus.IMPORTING);
        return statements.findById(statementId).orElseThrow();
    }

    private static String fileWithLines(String run, int count) {
        StringBuilder csv = new StringBuilder(HEADER);
        for (int i = 1; i <= count; i++) {
            csv.append(run).append('-').append(i).append(",2027-08-01,10.00,CR,FLW-").append(run).append('-')
                    .append(i).append(",TRANSFER\n");
        }
        return csv.toString();
    }
}
