package com.olusegunlight.reconciliation.run.controller;

import com.olusegunlight.reconciliation.run.dto.BreakResponse;
import com.olusegunlight.reconciliation.run.dto.RunResponse;
import com.olusegunlight.reconciliation.run.entity.BreakKind;
import com.olusegunlight.reconciliation.run.entity.ReconciliationRun;
import com.olusegunlight.reconciliation.run.service.ReconciliationRunService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
public class ReconciliationRunController {

    private final ReconciliationRunService runService;

    public ReconciliationRunController(ReconciliationRunService runService) {
        this.runService = runService;
    }

    @PostMapping("/api/v1/statements/{statementId}/reconciliation")
    ResponseEntity<RunResponse> reconcile(@PathVariable UUID statementId) {
        ReconciliationRun run = runService.reconcile(statementId);
        return ResponseEntity.created(URI.create("/api/v1/runs/" + run.getId()))
                .body(RunResponse.from(run, runService.breakdownOf(run.getId())));
    }

    @GetMapping("/api/v1/runs/{runId}")
    RunResponse get(@PathVariable UUID runId) {
        return RunResponse.from(runService.get(runId), runService.breakdownOf(runId));
    }

    @GetMapping("/api/v1/runs/{runId}/breaks")
    List<BreakResponse> breaks(@PathVariable UUID runId, @RequestParam(required = false) BreakKind kind) {
        return runService.breaksOf(runId, kind).stream().map(BreakResponse::from).toList();
    }
}
