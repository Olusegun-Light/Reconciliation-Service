package com.olusegunlight.reconciliation.statement.parser;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.domain.Money;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class CsvStatementParserTest {

    private static final String HEADER = "id,value_date,amount,direction,reference,narration\n";

    private final CsvStatementParser parser = new CsvStatementParser();

    @Test
    void readsLinesAndTranslatesTheBankDirection() {
        List<ParsedLine> lines = parse(HEADER
                + "S1,2026-12-26,5000.00,CR,FLW-1,TRF FROM ADA OBI\n"
                + "S2,2026-12-27,150.50,DR,,BANK CHARGE\n");

        assertThat(lines).hasSize(2);
        ParsedLine first = lines.getFirst();
        assertThat(first.lineNumber()).isEqualTo(2);
        assertThat(first.line().valueDate()).isEqualTo(LocalDate.of(2026, 12, 26));
        assertThat(first.line().amount()).isEqualTo(new Money(500_000, "NGN"));
        assertThat(first.line().flow()).isEqualTo(Flow.IN);
        assertThat(lines.get(1).line().flow()).isEqualTo(Flow.OUT);
        assertThat(lines.get(1).line().reference()).isEmpty();
    }

    @Test
    void reportsEveryBadLineWithItsLineNumber() {
        InvalidStatementFileException ex = parseExpectingErrors(HEADER
                + "S1,2026-12-26,5000.00,CR,FLW-1,OK\n"
                + "S2,26/12/2026,10.00,CR,FLW-2,BAD DATE\n"
                + "S3,2026-12-26,10.005,CR,FLW-3,BAD AMOUNT\n"
                + "S4,2026-12-26,10.00,IN,FLW-4,BAD DIRECTION\n");

        assertThat(ex.getErrors()).extracting(LineError::line).containsExactly(3, 4, 5);
        assertThat(ex.getErrors().get(0).message()).contains("value_date");
        assertThat(ex.getErrors().get(1).message()).contains("10.005");
        assertThat(ex.getErrors().get(2).message()).contains("CR or DR");
    }

    @Test
    void lineNumbersStayTrueAcrossBlankLinesAndQuotedLineBreaks() {
        List<ParsedLine> lines = parse(HEADER
                + "S1,2026-12-26,10.00,CR,FLW-1,\"TRF FROM\nADA OBI\"\n"
                + "\n"
                + "S2,2026-12-26,20.00,CR,FLW-2,OK\n");

        assertThat(lines).extracting(ParsedLine::lineNumber).containsExactly(2, 5);
        assertThat(lines.getFirst().line().narration()).isEqualTo("TRF FROM\nADA OBI");
    }

    @Test
    void rejectsAFileWithTheWrongColumns() {
        InvalidStatementFileException ex = parseExpectingErrors("date,amount\n2026-12-26,10.00\n");

        assertThat(ex.getErrors()).singleElement().satisfies(error -> {
            assertThat(error.line()).isEqualTo(1);
            assertThat(error.message()).startsWith("Expected columns");
        });
    }

    @Test
    void rejectsAFileWithOnlyAHeader() {
        InvalidStatementFileException ex = parseExpectingErrors(HEADER);

        assertThat(ex.getErrors()).extracting(LineError::message).containsExactly("The file has no statement lines");
    }

    @Test
    void rejectsAnIdUsedTwiceInOneFile() {
        InvalidStatementFileException ex = parseExpectingErrors(HEADER
                + "S1,2026-12-26,10.00,CR,FLW-1,FIRST\n"
                + "S1,2026-12-26,20.00,CR,FLW-2,AGAIN\n");

        assertThat(ex.getErrors()).containsExactly(new LineError(3, "id S1 already used on line 2"));
    }

    private List<ParsedLine> parse(String csv) {
        return parser.parse(csv.getBytes(StandardCharsets.UTF_8));
    }

    private InvalidStatementFileException parseExpectingErrors(String csv) {
        return catchThrowableOfType(InvalidStatementFileException.class, () -> parse(csv));
    }
}
