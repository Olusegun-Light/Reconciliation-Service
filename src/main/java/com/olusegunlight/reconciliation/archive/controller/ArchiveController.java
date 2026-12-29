package com.olusegunlight.reconciliation.archive.controller;

import com.olusegunlight.reconciliation.archive.document.RawStatementSummary;
import com.olusegunlight.reconciliation.archive.repository.RawStatementRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ArchiveController {

    private final RawStatementRepository archive;

    public ArchiveController(RawStatementRepository archive) {
        this.archive = archive;
    }

    @GetMapping("/api/v1/archive")
    List<RawStatementSummary> byFormat(@RequestParam String format) {
        return archive.findByFormatOrderByArchivedAtDesc(format);
    }
}
