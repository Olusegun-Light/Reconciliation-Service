package com.olusegunlight.reconciliation.ledger.controller;

import com.olusegunlight.reconciliation.ledger.dto.LedgerLineResponse;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/ledger-lines")
public class LedgerLineController {

    private final LedgerLineRepository lines;

    public LedgerLineController(LedgerLineRepository lines) {
        this.lines = lines;
    }

    @GetMapping
    public List<LedgerLineResponse> between(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("'to' must not be before 'from'");
        }
        return lines.findByPostedOnBetweenOrderByPostedOnAscEntryIdAsc(from, to)
                .stream().map(LedgerLineResponse::from).toList();
    }
}
