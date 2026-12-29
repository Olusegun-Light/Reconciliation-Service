package com.olusegunlight.reconciliation.archive;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.archive.document.RawStatement;
import com.olusegunlight.reconciliation.archive.repository.RawStatementRepository;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class StatementArchiveTest {

    private static final String HEADER = "id,value_date,amount,direction,reference,narration\n";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    RawStatementRepository archive;

    @Autowired
    StatementRepository statements;

    @Test
    void anUploadedCsvIsArchivedAndComesBackByteForByte() {
        String csv = HEADER + "A1,2027-09-01,5000.00,CR,FLW-A1,TRF " + UUID.randomUUID() + "\n";

        String statementId = idOf(upload("september.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)));
        MvcTestResult raw = mvc.get().uri("/api/v1/statements/{id}/raw", statementId).exchange();

        assertThat(raw).hasStatusOk().hasHeader("Content-Disposition", "attachment; filename=\"september.csv\"");
        assertThat(raw.getResponse().getContentAsByteArray()).isEqualTo(csv.getBytes(StandardCharsets.UTF_8));
        RawStatement document = archive.findById(sha256(csv.getBytes(StandardCharsets.UTF_8))).orElseThrow();
        assertThat(document.format()).isEqualTo("CSV");
        assertThat(document.attributes().get("columns"))
                .isEqualTo(List.of("id", "value_date", "amount", "direction", "reference", "narration"));
    }

    @Test
    void aCamtFileIsArchivedWithDifferentAttributes() throws IOException {
        byte[] xml;
        try (InputStream in = getClass().getResourceAsStream("/statements/camt053-december.xml")) {
            xml = in.readAllBytes();
        }
        statements.findByFileHash(sha256(xml)).ifPresent(statements::delete);

        upload("december.xml", "application/xml", xml);

        RawStatement document = archive.findById(sha256(xml)).orElseThrow();
        assertThat(document.format()).isEqualTo("CAMT053");
        assertThat(document.attributes())
                .containsEntry("namespace", "urn:iso:std:iso:20022:tech:xsd:camt.053.001.08")
                .containsEntry("entries", 3L);
    }

    @Test
    void aRejectedFileIsNotArchived() {
        byte[] bad = (HEADER + "A1,2027-09-01,abc,CR,FLW-A1,BAD " + UUID.randomUUID() + "\n")
                .getBytes(StandardCharsets.UTF_8);

        assertThat(upload("bad.csv", "text/csv", bad)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(archive.findById(sha256(bad))).isEmpty();
    }

    @Test
    void aStatementWithoutAnArchivedCopyIsNotFound() {
        Statement bulk = statements.saveAndFlush(
                new Statement("bulk.csv", sha256(UUID.randomUUID().toString().getBytes()), 10, Instant.now()));

        assertThat(mvc.get().uri("/api/v1/statements/{id}/raw", bulk.getId()).exchange())
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void totalsAddUpEachDirectionWithSql() {
        String csv = HEADER
                + "T1,2027-09-01,5000.00,CR,FLW-T1,IN ONE " + UUID.randomUUID() + "\n"
                + "T2,2027-09-01,150.00,CR,FLW-T2,IN TWO\n"
                + "T3,2027-09-02,75.00,DR,,BANK CHARGE\n";
        String statementId = idOf(upload("totals.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)));

        MvcTestResult totals = mvc.get().uri("/api/v1/statements/{id}/totals", statementId).exchange();

        assertThat(totals).bodyJson().extractingPath("$[0].currency").isEqualTo("NGN");
        assertThat(totals).bodyJson().extractingPath("$[0].totalIn").isEqualTo(515_000);
        assertThat(totals).bodyJson().extractingPath("$[0].totalOut").isEqualTo(7_500);
        assertThat(totals).bodyJson().extractingPath("$[0].net").isEqualTo(507_500);
        assertThat(totals).bodyJson().extractingPath("$[0].lineCount").isEqualTo(3);
    }

    @Test
    void theArchiveCanBeListedByFormatWithoutTheContent() {
        String csv = HEADER + "L1,2027-09-01,10.00,CR,FLW-L1,LIST " + UUID.randomUUID() + "\n";
        upload("listed.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        MvcTestResult listed = mvc.get().uri("/api/v1/archive?format=CSV").exchange();

        assertThat(listed).bodyJson().extractingPath("$[0].fileName").isEqualTo("listed.csv");
        assertThat(listed).bodyJson().doesNotHavePath("$[0].content");
    }

    @Test
    void dailyTotalsAreGroupedByValueDate() {
        String csv = HEADER
                + "D1,2027-09-01,100.00,CR,FLW-D1,DAY ONE " + UUID.randomUUID() + "\n"
                + "D2,2027-09-02,40.00,DR,,DAY TWO\n"
                + "D3,2027-09-02,60.00,CR,FLW-D3,DAY TWO\n";
        String statementId = idOf(upload("daily.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)));

        MvcTestResult daily = mvc.get().uri("/api/v1/statements/{id}/totals/daily", statementId).exchange();

        assertThat(daily).bodyJson().extractingPath("$[*].valueDate").asArray()
                .containsExactly("2027-09-01", "2027-09-02");
        assertThat(daily).bodyJson().extractingPath("$[1].totalIn").isEqualTo(6_000);
        assertThat(daily).bodyJson().extractingPath("$[1].totalOut").isEqualTo(4_000);
    }

    @Test
    void totalsForSeveralStatementsComeBackInTheOrderAsked() {
        String first = idOf(upload("many-1.csv", "text/csv", uniqueCsv("M1,2027-10-01,100.00,CR,FLW-M1,FIRST")));
        String second = idOf(upload("many-2.csv", "text/csv", uniqueCsv("M2,2027-10-01,30.00,DR,,SECOND")));

        MvcTestResult result = mvc.get().uri("/api/v1/statements/totals?ids={a},{b}", second, first).exchange();

        assertThat(result).bodyJson().extractingPath("$[*].statementId").asArray().containsExactly(second, first);
        assertThat(result).bodyJson().extractingPath("$[0].totals[0].totalOut").isEqualTo(3_000);
        assertThat(result).bodyJson().extractingPath("$[1].totals[0].totalIn").isEqualTo(10_000);
    }

    @Test
    void oneUnknownStatementMakesTheWholeRequestNotFound() {
        String known = idOf(upload("many-3.csv", "text/csv", uniqueCsv("M3,2027-10-01,5.00,CR,FLW-M3,KNOWN")));

        assertThat(mvc.get().uri("/api/v1/statements/totals?ids={a},{b}", known, UUID.randomUUID()).exchange())
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    private static byte[] uniqueCsv(String line) {
        return (HEADER + line + " " + UUID.randomUUID() + "\n").getBytes(StandardCharsets.UTF_8);
    }

    private MvcTestResult upload(String fileName, String contentType, byte[] content) {
        MockMultipartFile file = new MockMultipartFile("file", fileName, contentType, content);
        return mvc.post().uri("/api/v1/statements").multipart().file(file).exchange();
    }

    private static String idOf(MvcTestResult result) {
        return JsonMapper.builder().build().readTree(result.getResponse().getContentAsByteArray()).get("id").asString();
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
