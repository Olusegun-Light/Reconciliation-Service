package com.olusegunlight.reconciliation.breaks.controller;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.breaks.repository.BreakNoteRepository;
import com.olusegunlight.reconciliation.breaks.service.BreakReportService;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import com.olusegunlight.reconciliation.run.repository.BreakRepository;
import com.olusegunlight.reconciliation.run.repository.ReconciliationRunRepository;
import com.olusegunlight.reconciliation.support.MutableClock;
import com.olusegunlight.reconciliation.support.TestClockConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class})
class BreakReportControllerTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    MutableClock clock;

    @Autowired
    BreakReportService reports;

    @Autowired
    BreakNoteRepository notes;

    @Autowired
    BreakRepository breaks;

    @Autowired
    LedgerLineRepository ledgerLines;

    @Autowired
    ReconciliationRunRepository runs;

    @BeforeEach
    void twoBreaksOpenedOnTheFirstOfJuly() {
        clock.setTo(Instant.parse("2027-07-01T09:00:00Z"));
        String csv = "id,value_date,amount,direction,reference,narration\n"
                + "S1,2027-07-01,75.00,DR,,SMS FEE " + UUID.randomUUID() + "\n"
                + "S2,2027-07-01,20.00,DR,,STAMP DUTY\n";
        MockMultipartFile file = new MockMultipartFile("file", "july.csv", "text/csv",
                csv.getBytes(StandardCharsets.UTF_8));
        String statementId = idOf(mvc.post().uri("/api/v1/statements").multipart().file(file).exchange());
        assertThat(mvc.post().uri("/api/v1/statements/{id}/reconciliation", statementId).exchange())
                .hasStatus(HttpStatus.CREATED);
    }

    @AfterEach
    void cleanUp() {
        clock.reset();
        notes.deleteAll();
        breaks.deleteAll();
        ledgerLines.deleteAll();
        runs.deleteAll();
    }

    @Test
    void theReportShowsHowLongEachBreakHasBeenOpen() {
        clock.advance(Duration.ofDays(10));

        MvcTestResult report = mvc.get().uri("/api/v1/breaks/report").exchange();

        assertThat(report).hasStatusOk();
        assertThat(report).bodyJson().extractingPath("$.length()").isEqualTo(2);
        assertThat(report).bodyJson().extractingPath("$[0].openedOn").isEqualTo("2027-07-01");
        assertThat(report).bodyJson().extractingPath("$[0].daysOpen").isEqualTo(10);
        assertThat(report).bodyJson().extractingPath("$[0].ageBucket").isEqualTo("OVERDUE");
    }

    @Test
    void theCsvHasAHeaderAndOneRowPerBreak() {
        MvcTestResult result = mvc.get().uri("/api/v1/breaks/report.csv").exchange();

        assertThat(result).hasStatusOk()
                .hasHeader("Content-Disposition", "attachment; filename=\"open-breaks.csv\"");
        assertThat(result.getResponse().getContentType()).startsWith("text/csv");
        String[] lines = new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8)
                .split("\n");
        assertThat(lines).hasSize(3);
        assertThat(lines[0]).isEqualTo("breakId,runId,kind,status,assignedTo,openedOn,daysOpen,ageBucket,"
                + "amountDifferenceMinor,ledgerEntryId");
        assertThat(lines[1]).contains(",ONLY_IN_BANK,OPEN,,2027-07-01,0,NEW,");
    }

    @Test
    void anAgedBreakIsFlaggedOnlyOnce() {
        clock.advance(Duration.ofDays(7));
        assertThat(reports.flagAgedBreaks()).isEmpty();

        clock.advance(Duration.ofDays(1));
        assertThat(reports.flagAgedBreaks()).hasSize(2);
        assertThat(reports.flagAgedBreaks()).isEmpty();
    }

    @Test
    void formulaLikeTextIsNeutralisedForSpreadsheets() {
        assertThat(BreakReportController.neutralise("=HYPERLINK(\"http://evil\")"))
                .isEqualTo("'=HYPERLINK(\"http://evil\")");
        assertThat(BreakReportController.neutralise("ada")).isEqualTo("ada");
        assertThat(BreakReportController.neutralise(null)).isNull();
    }

    @Test
    void theReportCanBeFilteredByAgeBucket() {
        clock.advance(Duration.ofDays(4));

        assertThat(mvc.get().uri("/api/v1/breaks/report?bucket=THIS_WEEK").exchange())
                .bodyJson().extractingPath("$.length()").isEqualTo(2);
        assertThat(mvc.get().uri("/api/v1/breaks/report?bucket=OVERDUE").exchange())
                .bodyJson().extractingPath("$.length()").isEqualTo(0);
    }

    @Test
    void theSummaryListsEveryBucketEvenWhenEmpty() {
        MvcTestResult summary = mvc.get().uri("/api/v1/breaks/report/summary").exchange();

        assertThat(summary).bodyJson().extractingPath("$.NEW").isEqualTo(2);
        assertThat(summary).bodyJson().extractingPath("$.THIS_WEEK").isEqualTo(0);
        assertThat(summary).bodyJson().extractingPath("$.OVERDUE").isEqualTo(0);
    }

    private static String idOf(MvcTestResult result) {
        return JsonMapper.builder().build().readTree(result.getResponse().getContentAsByteArray()).get("id").asString();
    }
}
