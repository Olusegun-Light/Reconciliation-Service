package com.olusegunlight.reconciliation.archive.controller;

import com.olusegunlight.reconciliation.archive.document.RawStatement;
import com.olusegunlight.reconciliation.archive.service.StatementArchive;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.service.StatementImportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
public class RawStatementController {

    private final StatementImportService statements;
    private final StatementArchive archive;

    public RawStatementController(StatementImportService statements, StatementArchive archive) {
        this.statements = statements;
        this.archive = archive;
    }

    @GetMapping("/api/v1/statements/{id}/raw")
    ResponseEntity<byte[]> raw(@PathVariable UUID id) {
        Statement statement = statements.get(id);
        return archive.find(statement.getFileHash())
                .map(RawStatementController::download)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private static ResponseEntity<byte[]> download(RawStatement document) {
        MediaType type = StatementArchive.CAMT_053.equals(document.format())
                ? MediaType.APPLICATION_XML
                : MediaType.parseMediaType("text/csv");
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(document.fileName()).build().toString())
                .body(document.content().getBytes(StandardCharsets.UTF_8));
    }
}
