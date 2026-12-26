package com.olusegunlight.reconciliation.statement.controller;

import com.olusegunlight.reconciliation.statement.dto.StatementLineResponse;
import com.olusegunlight.reconciliation.statement.dto.StatementResponse;
import com.olusegunlight.reconciliation.statement.entity.Statement;
import com.olusegunlight.reconciliation.statement.service.StatementImportService;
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
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/statements")
public class StatementController {

    private final StatementImportService importService;

    public StatementController(StatementImportService importService) {
        this.importService = importService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<StatementResponse> upload(@RequestPart("file") MultipartFile file) throws IOException {
        Statement saved = importService.importFile(file.getOriginalFilename(), file.getBytes());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(StatementResponse.from(saved));
    }

    @GetMapping("/{id}")
    StatementResponse get(@PathVariable UUID id) {
        return StatementResponse.from(importService.get(id));
    }

    @GetMapping
    List<StatementResponse> list() {
        return importService.list().stream().map(StatementResponse::from).toList();
    }

    @GetMapping("/{id}/lines")
    List<StatementLineResponse> lines(@PathVariable UUID id) {
        return importService.lines(id).stream().map(StatementLineResponse::from).toList();
    }
}
