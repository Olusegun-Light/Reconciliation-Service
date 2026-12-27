package com.olusegunlight.reconciliation.statement.controller;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.statement.repository.StatementLineRepository;
import com.olusegunlight.reconciliation.statement.repository.StatementRepository;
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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class StatementControllerTest {

    private static final String CSV = """
            id,value_date,amount,direction,reference,narration
            S1,2026-12-26,5000.00,CR,FLW-1,TRF FROM ADA OBI
            """;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    StatementRepository statements;

    @Autowired
    StatementLineRepository lines;

    @BeforeEach
    void cleanTable() {
        statements.deleteAll();
    }

    @Test
    void uploadingAFileCreatesAStatement() {
        MvcTestResult result = upload("december.csv", CSV);

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).hasHeader("Location", "http://localhost/api/v1/statements/"
                + statements.findAll().getFirst().getId());
        assertThat(result).bodyJson().extractingPath("$.fileName").isEqualTo("december.csv");
        assertThat(result).bodyJson().extractingPath("$.fileHash").asString().hasSize(64);
        assertThat(statements.count()).isEqualTo(1);
        assertThat(result).bodyJson().extractingPath("$.lineCount").isEqualTo(1);
        assertThat(lines.count()).isEqualTo(1);
    }

    @Test
    void uploadingTheSameBytesAgainIsRejectedEvenUnderAnotherName() {
        upload("december.csv", CSV);

        MvcTestResult again = upload("december-copy.csv", CSV);

        assertThat(again).hasStatus(HttpStatus.CONFLICT);
        assertThat(again).bodyJson().extractingPath("$.existingStatementId")
                .isEqualTo(statements.findAll().getFirst().getId().toString());
        assertThat(statements.count()).isEqualTo(1);
    }

    @Test
    void anEmptyFileIsABadRequest() {
        assertThat(upload("empty.csv", "")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void anUnknownIdIsNotFound() {
        assertThat(mvc.get().uri("/api/v1/statements/{id}", "00000000-0000-0000-0000-000000000000").exchange())
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void listsStatementsNewestFirst() {
        upload("november.csv", CSV + "S2,2026-11-30,10.00,DR,FLW-2,FEE\n");
        upload("december.csv", CSV);

        MvcTestResult result = mvc.get().uri("/api/v1/statements").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$[*].fileName").asArray()
                .containsExactly("december.csv", "november.csv");
    }

    @Test
    void aFileWithBadLinesIsRejectedWholeWithTheLineNumbers() {
        MvcTestResult result = upload("broken.csv", CSV + "S2,2026-12-26,abc,CR,FLW-2,TYPO\n");

        assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result).bodyJson().extractingPath("$.errors[0].line").isEqualTo(3);
        assertThat(result).bodyJson().extractingPath("$.errors[0].message").isEqualTo("amount is not a number: abc");
        assertThat(statements.count()).isZero();
        assertThat(lines.count()).isZero();
    }

    @Test
    void returnsTheLinesOfAStatementInFileOrder() {
        upload("december.csv", CSV + "S2,2026-12-27,150.50,DR,,BANK CHARGE\n");
        String id = statements.findAll().getFirst().getId().toString();

        MvcTestResult result = mvc.get().uri("/api/v1/statements/{id}/lines", id).exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$[*].bankLineId").asArray().containsExactly("S1", "S2");
        assertThat(result).bodyJson().extractingPath("$[1].amountMinor").isEqualTo(15_050);
        assertThat(result).bodyJson().extractingPath("$[1].flow").isEqualTo("OUT");
    }

    @Test
    void linesOfAnUnknownStatementAreNotFound() {
        assertThat(mvc.get().uri("/api/v1/statements/{id}/lines", "00000000-0000-0000-0000-000000000000").exchange())
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void aCamt053FileIsImportedThroughTheSameEndpoint() throws IOException {
        byte[] xml;
        try (InputStream in = getClass().getResourceAsStream("/statements/camt053-december.xml")) {
            xml = in.readAllBytes();
        }
        MockMultipartFile file = new MockMultipartFile("file", "december.xml", "application/xml", xml);

        MvcTestResult result = mvc.post().uri("/api/v1/statements").multipart().file(file).exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyJson().extractingPath("$.lineCount").isEqualTo(2);
    }

    private MvcTestResult upload(String fileName, String content) {
        MockMultipartFile file = new MockMultipartFile("file", fileName, "text/csv",
                content.getBytes(StandardCharsets.UTF_8));
        return mvc.post().uri("/api/v1/statements").multipart().file(file).exchange();
    }
}
