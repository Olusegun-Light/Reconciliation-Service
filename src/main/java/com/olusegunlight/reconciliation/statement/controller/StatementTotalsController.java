package com.olusegunlight.reconciliation.statement.controller;

import com.olusegunlight.reconciliation.statement.dto.CurrencyTotals;
import com.olusegunlight.reconciliation.statement.dto.DailyTotals;
import com.olusegunlight.reconciliation.statement.repository.StatementTotalsQuery;
import com.olusegunlight.reconciliation.statement.service.StatementImportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class StatementTotalsController {

    private final StatementImportService statements;
    private final StatementTotalsQuery totals;

    public StatementTotalsController(StatementImportService statements, StatementTotalsQuery totals) {
        this.statements = statements;
        this.totals = totals;
    }

    @GetMapping("/api/v1/statements/{id}/totals")
    List<CurrencyTotals> totals(@PathVariable UUID id) {
        statements.get(id);
        return totals.totalsFor(id);
    }

    @GetMapping("/api/v1/statements/{id}/totals/daily")
    List<DailyTotals> dailyTotals(@PathVariable UUID id) {
        statements.get(id);
        return totals.dailyTotalsFor(id);
    }
}
