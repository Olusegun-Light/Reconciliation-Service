package com.olusegunlight.reconciliation.statement.parser;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.domain.Money;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class Camt053StatementParserTest {

    private static final String SAMPLE = "/statements/camt053-december.xml";

    private final Camt053StatementParser parser = new Camt053StatementParser();

    @Test
    void readsBookedEntriesAndSkipsPendingOnes() throws IOException {
        List<ParsedLine> lines = parser.parse(sample());

        assertThat(lines).extracting(parsed -> parsed.line().id()).containsExactly("E1", "E2");

        ParsedLine credit = lines.getFirst();
        assertThat(credit.lineNumber()).isEqualTo(1);
        assertThat(credit.line().amount()).isEqualTo(new Money(500_000, "NGN"));
        assertThat(credit.line().flow()).isEqualTo(Flow.IN);
        assertThat(credit.line().reference()).isEqualTo("FLW-1");
        assertThat(credit.line().narration()).isEqualTo("TRF FROM ADA OBI");

        ParsedLine charge = lines.get(1);
        assertThat(charge.line().flow()).isEqualTo(Flow.OUT);
        assertThat(charge.line().reference()).isEmpty();
    }

    @Test
    void reportsEveryBadEntryWithItsNumber() {
        InvalidStatementFileException ex = parseExpectingErrors(document(
                entry("E1", "NGN", "10.00", "CRDT", "2026-12-26"),
                entry("E2", "NGN", "10.005", "CRDT", "2026-12-26"),
                entry("E3", "NGN", "10.00", "CREDIT", "2026-12-26"),
                entry("E4", "NGN", "10.00", "DBIT", "26/12/2026")));

        assertThat(ex.getErrors()).extracting(LineError::line).containsExactly(2, 3, 4);
        assertThat(ex.getErrors().get(0).message()).isEqualTo("Entry 2: More than 2 decimal places: 10.005");
        assertThat(ex.getErrors().get(1).message()).contains("CRDT or DBIT");
        assertThat(ex.getErrors().get(2).message()).contains("ValDt/Dt");
    }

    @Test
    void takesTheCurrencyFromTheAmountElement() {
        List<ParsedLine> lines = parser.parse(document(entry("E1", "USD", "12.50", "CRDT", "2026-12-26")));

        assertThat(lines.getFirst().line().amount()).isEqualTo(new Money(1_250, "USD"));
    }

    @Test
    void refusesToResolveExternalEntities() {
        String xxe = """
                <?xml version="1.0"?>
                <!DOCTYPE Document [<!ENTITY secret SYSTEM "file:///etc/hosts">]>
                <Document><BkToCstmrStmt><Stmt><Ntry>
                  <NtryRef>&secret;</NtryRef>
                </Ntry></Stmt></BkToCstmrStmt></Document>
                """;

        InvalidStatementFileException ex = parseExpectingErrors(xxe.getBytes(StandardCharsets.UTF_8));

        assertThat(ex.getErrors()).singleElement()
                .satisfies(error -> assertThat(error.message()).startsWith("Not a valid camt.053 file"));
    }

    @Test
    void choosesItselfOnlyForXml() {
        CsvStatementParser csv = new CsvStatementParser();
        byte[] xml = "\uFEFF  <Document/>".getBytes(StandardCharsets.UTF_8);
        byte[] csvFile = "id,value_date\n".getBytes(StandardCharsets.UTF_8);

        assertThat(parser.supports(xml)).isTrue();
        assertThat(csv.supports(xml)).isFalse();
        assertThat(parser.supports(csvFile)).isFalse();
        assertThat(csv.supports(csvFile)).isTrue();
    }

    @Test
    void fallsBackToTheBookingDateWhenThereIsNoValueDate() {
        String entry = """
                <Ntry>
                  <NtryRef>E1</NtryRef>
                  <Amt Ccy="NGN">10.00</Amt>
                  <CdtDbtInd>CRDT</CdtDbtInd>
                  <Sts><Cd>BOOK</Cd></Sts>
                  <BookgDt><Dt>2026-12-24</Dt></BookgDt>
                </Ntry>
                """;

        List<ParsedLine> lines = parser.parse(document(entry));

        assertThat(lines.getFirst().line().valueDate()).isEqualTo(LocalDate.of(2026, 12, 24));
    }

    @Test
    void usesAdditionalEntryInformationWhenThereIsNoRemittanceText() {
        String entry = """
                <Ntry>
                  <NtryRef>E1</NtryRef>
                  <Amt Ccy="NGN">10.00</Amt>
                  <CdtDbtInd>DBIT</CdtDbtInd>
                  <Sts><Cd>BOOK</Cd></Sts>
                  <ValDt><Dt>2026-12-26</Dt></ValDt>
                  <AddtlNtryInf>SMS ALERT FEE</AddtlNtryInf>
                </Ntry>
                """;

        List<ParsedLine> lines = parser.parse(document(entry));

        assertThat(lines.getFirst().line().narration()).isEqualTo("SMS ALERT FEE");
    }

    private static byte[] sample() throws IOException {
        try (InputStream in = Camt053StatementParserTest.class.getResourceAsStream(SAMPLE)) {
            return in.readAllBytes();
        }
    }

    private static String entry(String ref, String currency, String amount, String creditDebit, String valueDate) {
        return """
                <Ntry>
                  <NtryRef>%s</NtryRef>
                  <Amt Ccy="%s">%s</Amt>
                  <CdtDbtInd>%s</CdtDbtInd>
                  <Sts><Cd>BOOK</Cd></Sts>
                  <ValDt><Dt>%s</Dt></ValDt>
                </Ntry>
                """.formatted(ref, currency, amount, creditDebit, valueDate);
    }

    private static byte[] document(String... entries) {
        String xml = "<Document><BkToCstmrStmt><Stmt>" + String.join("", entries) + "</Stmt></BkToCstmrStmt>"
                + "</Document>";
        return xml.getBytes(StandardCharsets.UTF_8);
    }

    private InvalidStatementFileException parseExpectingErrors(byte[] content) {
        return catchThrowableOfType(InvalidStatementFileException.class, () -> parser.parse(content));
    }
}
