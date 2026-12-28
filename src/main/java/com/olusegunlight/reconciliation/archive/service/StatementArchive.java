package com.olusegunlight.reconciliation.archive.service;

import com.olusegunlight.reconciliation.archive.document.RawStatement;
import com.olusegunlight.reconciliation.archive.repository.RawStatementRepository;
import com.olusegunlight.reconciliation.statement.parser.StatementParser;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class StatementArchive {

    public static final String CSV = "CSV";
    public static final String CAMT_053 = "CAMT053";

    private static final Pattern ENTRY = Pattern.compile("<Ntry>");
    private static final Pattern NAMESPACE = Pattern.compile("xmlns=\"([^\"]+)\"");

    private final RawStatementRepository documents;
    private final Clock clock;

    public StatementArchive(RawStatementRepository documents, Clock clock) {
        this.documents = documents;
        this.clock = clock;
    }

    public RawStatement archive(String fileName, String fileHash, byte[] content) {
        String text = new String(content, StandardCharsets.UTF_8);
        boolean xml = StatementParser.looksLikeXml(content);
        RawStatement document = new RawStatement(fileHash, fileName, xml ? CAMT_053 : CSV, content.length,
                Instant.now(clock), xml ? camtAttributes(text) : csvAttributes(text), text);
        return documents.save(document);
    }

    public Optional<RawStatement> find(String fileHash) {
        return documents.findById(fileHash);
    }

    private static Map<String, Object> csvAttributes(String text) {
        String header = text.lines().findFirst().orElse("");
        List<String> columns = Arrays.stream(header.split(",")).map(String::trim).toList();
        return Map.of("columns", columns, "lines", Math.max(0, text.lines().count() - 1));
    }

    private static Map<String, Object> camtAttributes(String text) {
        Matcher namespace = NAMESPACE.matcher(text);
        return Map.of(
                "namespace", namespace.find() ? namespace.group(1) : "unknown",
                "entries", ENTRY.matcher(text).results().count());
    }
}
