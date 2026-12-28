package com.olusegunlight.reconciliation.breaks.controller;

import com.olusegunlight.reconciliation.breaks.dto.BreakReportRow;
import com.olusegunlight.reconciliation.breaks.service.AgeBucket;
import com.olusegunlight.reconciliation.breaks.service.BreakReportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvSchema;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/breaks")
public class BreakReportController {

    private static final MediaType TEXT_CSV = MediaType.parseMediaType("text/csv");

    private final BreakReportService reports;
    private final CsvMapper csv = CsvMapper.builder().build();

    public BreakReportController(BreakReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/report")
    List<BreakReportRow> report(@RequestParam(required = false) AgeBucket bucket) {
        return reports.unresolved().stream()
                .filter(row -> bucket == null || row.ageBucket() == bucket)
                .toList();
    }

    @GetMapping("/report.csv")
    ResponseEntity<String> reportCsv() {
        CsvSchema schema = csv.schemaFor(BreakReportRow.class).withHeader();
        String body = csv.writer(schema).writeValueAsString(reports.unresolved().stream()
                .map(BreakReportController::safeForSpreadsheets)
                .toList());
        return ResponseEntity.ok()
                .contentType(TEXT_CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("open-breaks.csv").build().toString())
                .body(body);
    }

    @GetMapping("/report/summary")
    Map<AgeBucket, Long> summary() {
        return reports.summary();
    }

    private static BreakReportRow safeForSpreadsheets(BreakReportRow row) {
        return new BreakReportRow(row.breakId(), row.runId(), row.kind(), row.status(), neutralise(row.assignedTo()),
                row.openedOn(), row.daysOpen(), row.ageBucket(), row.amountDifferenceMinor(),
                neutralise(row.ledgerEntryId()));
    }

    static String neutralise(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        char first = text.charAt(0);
        boolean formula = "=+-@\t\r".indexOf(first) >= 0;
        return formula ? "'" + text : text;
    }
}
