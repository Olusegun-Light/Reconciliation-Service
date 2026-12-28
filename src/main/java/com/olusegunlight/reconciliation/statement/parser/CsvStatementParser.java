package com.olusegunlight.reconciliation.statement.parser;

import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.domain.Money;
import com.olusegunlight.reconciliation.domain.StatementLine;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.MappingIterator;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvReadFeature;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class CsvStatementParser implements StatementParser {

    public static final List<String> COLUMNS = List.of("id", "value_date", "amount", "direction", "reference",
            "narration");

    private static final String CURRENCY = "NGN";

    private final CsvMapper mapper = CsvMapper.builder().enable(CsvReadFeature.WRAP_AS_ARRAY).build();

    @Override
    public boolean supports(byte[] content) {
        return !StatementParser.looksLikeXml(content);
    }

    @Override
    public List<ParsedLine> parse(byte[] content) {
        List<ParsedLine> lines = new ArrayList<>();
        List<LineError> errors = new ArrayList<>();
        Map<String, Integer> firstLineById = new HashMap<>();

        try (MappingIterator<String[]> rows = mapper.readerFor(String[].class).readValues(content)) {
            checkHeader(rows);
            while (rows.hasNextValue()) {
                int lineNumber = rows.currentLocation().getLineNr();
                String[] row = rows.nextValue();
                if (row.length == 1 && row[0].isBlank()) {
                    continue;
                }
                try {
                    StatementLine line = toStatementLine(row);
                    Integer firstSeen = firstLineById.putIfAbsent(line.id(), lineNumber);
                    if (firstSeen != null) {
                        throw new IllegalArgumentException("id " + line.id() + " already used on line " + firstSeen);
                    }
                    lines.add(new ParsedLine(lineNumber, line));
                } catch (IllegalArgumentException e) {
                    errors.add(new LineError(lineNumber, e.getMessage()));
                }
            }

        } catch (JacksonException e) {
            int line = e.getLocation() == null ? 0 : e.getLocation().getLineNr();
            String message = "Not valid CSV: " + e.getOriginalMessage();
            throw new InvalidStatementFileException(List.of(new LineError(line, message)));
        }

        if (!errors.isEmpty()) {
            throw new InvalidStatementFileException(errors);
        }
        if (lines.isEmpty()) {
            throw new InvalidStatementFileException(List.of(new LineError(2, "The file has no statement lines")));
        }
        return List.copyOf(lines);
    }

    private static void checkHeader(MappingIterator<String[]> rows) {
        if (!rows.hasNextValue()) {
            throw new InvalidStatementFileException(List.of(new LineError(1, "The file has no header row")));
        }
        List<String> header = Arrays.stream(rows.nextValue())
                .map(column -> column.trim().toLowerCase(Locale.ROOT))
                .toList();
        if (!header.equals(COLUMNS)) {
            throw new InvalidStatementFileException(List.of(new LineError(1,
                    "Expected columns " + String.join(",", COLUMNS) + " but found " + String.join(",", header))));
        }
    }

    public static StatementLine toStatementLine(String[] row) {
        if (row.length != COLUMNS.size()) {
            throw new IllegalArgumentException("Expected " + COLUMNS.size() + " values but found " + row.length);
        }
        String id = row[0].trim();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("id is required");
        }
        return new StatementLine(id, parseDate(row[1]), parseAmount(row[2]), parseDirection(row[3]), row[4], row[5]);
    }

    private static LocalDate parseDate(String raw) {
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("value_date must look like 2026-12-31: " + raw);
        }
    }

    private static Money parseAmount(String raw) {
        Money amount;
        try {
            amount = Money.parse(raw, CURRENCY);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("amount is not a number: " + raw);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("amount is too large: " + raw);
        }
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("amount must be greater than zero: " + raw);
        }
        return amount;
    }

    private static Flow parseDirection(String raw) {
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "CR" -> Flow.IN;
            case "DR" -> Flow.OUT;
            default -> throw new IllegalArgumentException("direction must be CR or DR: " + raw);
        };
    }
}
