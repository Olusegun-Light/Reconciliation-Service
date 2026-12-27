package com.olusegunlight.reconciliation.statement.parser;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.domain.Money;
import com.olusegunlight.reconciliation.domain.StatementLine;
import com.olusegunlight.reconciliation.statement.parser.Camt053Document.Entry;
import com.olusegunlight.reconciliation.statement.parser.Camt053Document.TransactionDetails;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.dataformat.xml.XmlMapper;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Component
public class Camt053StatementParser implements StatementParser {

    private static final String BOOKED = "BOOK";
    private static final String NOT_PROVIDED = "NOTPROVIDED";

    private final XmlMapper mapper = XmlMapper.builder().build();

    @Override
    public boolean supports(byte[] content) {
        return StatementParser.looksLikeXml(content);
    }

    @Override
    public List<ParsedLine> parse(byte[] content) {
        Camt053Document document;
        try {
            document = mapper.readValue(content, Camt053Document.class);
        } catch (JacksonException e) {
            int line = e.getLocation() == null ? 0 : e.getLocation().getLineNr();
            String message = "Not a valid camt.053 file: " + e.getOriginalMessage();
            throw new InvalidStatementFileException(List.of(new LineError(line, message)));
        }

        List<ParsedLine> lines = new ArrayList<>();
        List<LineError> errors = new ArrayList<>();
        int entryNumber = 0;
        for (Entry entry : entriesOf(document)) {
            entryNumber++;
            if (entry.status() == null || !BOOKED.equals(entry.status().code())) {
                continue;
            }
            try {
                lines.add(new ParsedLine(entryNumber, toStatementLine(entry)));
            } catch (IllegalArgumentException e) {
                errors.add(new LineError(entryNumber, "Entry " + entryNumber + ": " + e.getMessage()));
            }
        }

        if (!errors.isEmpty()) {
            throw new InvalidStatementFileException(errors);
        }
        if (lines.isEmpty()) {
            throw new InvalidStatementFileException(List.of(new LineError(0, "The file has no booked entries")));
        }
        return List.copyOf(lines);
    }

    private static List<Entry> entriesOf(Camt053Document document) {
        if (document == null || document.bankToCustomerStatement() == null
                || document.bankToCustomerStatement().statements() == null) {
            return List.of();
        }
        return document.bankToCustomerStatement().statements().stream()
                .filter(statement -> statement.entries() != null)
                .flatMap(statement -> statement.entries().stream())
                .toList();
    }

    private static StatementLine toStatementLine(Entry entry) {
        String id = required(entry.entryReference(), "NtryRef");
        if (entry.amount() == null) {
            throw new IllegalArgumentException("Amt is required");
        }
        Money amount = parseAmount(entry.amount().value(), entry.amount().currency());
        Flow flow = parseCreditDebit(entry.creditDebit());
        LocalDate valueDate = parseDate(dateOf(entry));

        TransactionDetails details = firstTransaction(entry);
        String reference = details == null || details.references() == null ? null : details.references().endToEndId();
        if (NOT_PROVIDED.equals(reference)) {
            reference = null;
        }
        String narration = details == null || details.remittance() == null ? null : details.remittance().unstructured();
        if (narration == null || narration.isBlank()) {
            narration = entry.additionalInformation();
        }

        return new StatementLine(id, valueDate, amount, flow, reference, narration);
    }

    private static String dateOf(Entry entry) {
        if (entry.valueDate() != null && entry.valueDate().date() != null) {
            return entry.valueDate().date();
        }
        return entry.bookingDate() == null ? null : entry.bookingDate().date();
    }


    private static TransactionDetails firstTransaction(Entry entry) {
        if (entry.details() == null || entry.details().transactions() == null
                || entry.details().transactions().isEmpty()) {
            return null;
        }
        return entry.details().transactions().getFirst();
    }

    private static String required(String value, String element) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(element + " is required");
        }
        return value.trim();
    }

    private static Money parseAmount(String raw, String currency) {
        String value = required(raw, "Amt");
        String ccy = required(currency, "Amt/@Ccy");
        Money amount;
        try {
            amount = Money.parse(value, ccy);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Amt is not a number: " + value);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Amt is too large: " + value);
        }
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("Amt must be greater than zero: " + value);
        }
        return amount;
    }

    private static Flow parseCreditDebit(String raw) {
        return switch (required(raw, "CdtDbtInd")) {
            case "CRDT" -> Flow.IN;
            case "DBIT" -> Flow.OUT;
            default -> throw new IllegalArgumentException("CdtDbtInd must be CRDT or DBIT: " + raw);
        };
    }

    private static LocalDate parseDate(String raw) {
        String value = required(raw, "ValDt/Dt or BookgDt/Dt");
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("ValDt/Dt must look like 2026-12-31: " + value);
        }
    }
}
