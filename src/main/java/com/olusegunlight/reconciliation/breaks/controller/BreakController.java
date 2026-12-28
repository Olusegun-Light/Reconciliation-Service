package com.olusegunlight.reconciliation.breaks.controller;

import com.olusegunlight.reconciliation.breaks.dto.BreakDetailResponse;
import com.olusegunlight.reconciliation.breaks.dto.NoteRequest;
import com.olusegunlight.reconciliation.breaks.dto.NoteResponse;
import com.olusegunlight.reconciliation.breaks.dto.ResolveRequest;
import com.olusegunlight.reconciliation.breaks.service.BreakService;
import com.olusegunlight.reconciliation.run.dto.BreakResponse;
import com.olusegunlight.reconciliation.run.entity.Break;
import com.olusegunlight.reconciliation.run.entity.BreakStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/breaks")
public class BreakController {

    private static final String OPERATOR = "X-Operator";

    private final BreakService breakService;

    public BreakController(BreakService breakService) {
        this.breakService = breakService;
    }

    @GetMapping("/{id}")
    ResponseEntity<BreakDetailResponse> get(@PathVariable UUID id) {
        return detail(breakService.get(id));
    }

    @PostMapping("/{id}/investigation")
    ResponseEntity<BreakDetailResponse> startInvestigating(
            @PathVariable UUID id,
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @RequestHeader(OPERATOR) @NotBlank @Size(max = 100) String operator) {
        return detail(breakService.startInvestigating(id, versionFrom(ifMatch), operator));
    }

    @PostMapping("/{id}/resolution")
    ResponseEntity<BreakDetailResponse> resolve(
            @PathVariable UUID id,
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @RequestHeader(OPERATOR) @NotBlank @Size(max = 100) String operator,
            @Valid @RequestBody ResolveRequest request) {
        return detail(breakService.resolve(id, versionFrom(ifMatch), operator, request.resolution()));
    }

    @PostMapping("/{id}/notes")
    ResponseEntity<NoteResponse> addNote(
            @PathVariable UUID id,
            @RequestHeader(OPERATOR) @NotBlank @Size(max = 100) String operator,
            @Valid @RequestBody NoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(NoteResponse.from(breakService.addNote(id, operator, request.body())));
    }

    private ResponseEntity<BreakDetailResponse> detail(Break found) {
        return ResponseEntity.ok()
                .eTag(String.valueOf(found.getVersion()))
                .body(BreakDetailResponse.from(found, breakService.notesOf(found.getId())));
    }

    private static long versionFrom(String ifMatch) {
        if (ifMatch == null || ifMatch.isBlank()) {
            throw new PreconditionRequiredException();
        }
        String value = ifMatch.trim();
        if (value.startsWith("W/")) {

            value = value.substring(2);
        }

        value = value.replace("\"", "");
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("If-Match must be an ETag from this API, got " + ifMatch);
        }
    }

    @PostMapping("/{id}/release")
    ResponseEntity<BreakDetailResponse> release(
            @PathVariable UUID id,
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @RequestHeader(OPERATOR) @NotBlank @Size(max = 100) String operator) {
        return detail(breakService.release(id, versionFrom(ifMatch), operator));
    }

    @GetMapping
    List<BreakResponse> search(@RequestParam BreakStatus status, @RequestParam(required = false) String assignedTo) {
        return breakService.search(status, assignedTo).stream().map(BreakResponse::from).toList();
    }
}
