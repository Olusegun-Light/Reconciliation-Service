package com.olusegunlight.reconciliation.statement.controller;

import com.olusegunlight.reconciliation.statement.batch.BulkImportService;
import com.olusegunlight.reconciliation.statement.batch.ImportRestartService;
import com.olusegunlight.reconciliation.statement.dto.ImportProgressResponse;
import com.olusegunlight.reconciliation.statement.dto.ImportRunResponse;
import com.olusegunlight.reconciliation.statement.dto.StatementResponse;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/statements")
public class BulkImportController {

    private final BulkImportService bulkImports;
    private final ImportRestartService restarts;

    public BulkImportController(BulkImportService bulkImports, ImportRestartService restarts) {
        this.bulkImports = bulkImports;
        this.restarts = restarts;
    }

    @PostMapping("/{id}/import/restart")
    ResponseEntity<StatementResponse> restart(@PathVariable UUID id) {
        return ResponseEntity.accepted().body(StatementResponse.from(restarts.restart(id)));
    }

    @PostMapping(path = "/bulk", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<StatementResponse> upload(@RequestPart("file") MultipartFile file) throws IOException {
        Statement accepted;
        try (InputStream content = file.getInputStream()) {
            accepted = bulkImports.accept(file.getOriginalFilename(), content);
        }
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/statements/{id}").buildAndExpand(accepted.getId()).toUri();
        return ResponseEntity.accepted().location(location).body(StatementResponse.from(accepted));
    }

    @GetMapping("/{id}/progress")
    ImportProgressResponse progress(@PathVariable UUID id) {
        return bulkImports.progress(id);
    }

    @GetMapping("/{id}/import/runs")
    List<ImportRunResponse> runs(@PathVariable UUID id) {
        return restarts.runsOf(id);
    }

    @PostMapping("/{id}/import/abandon")
    StatementResponse abandon(@PathVariable UUID id) {
        return StatementResponse.from(restarts.abandon(id));
    }
}
