package com.olusegunlight.reconciliation.statement.repository;

import com.olusegunlight.reconciliation.statement.dto.CurrencyTotals;
import com.olusegunlight.reconciliation.statement.dto.DailyTotals;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class StatementTotalsQuery {

    private static final String TOTALS = """
            SELECT currency,
                   COALESCE(SUM(amount_minor) FILTER (WHERE flow = 'IN'), 0)  AS total_in,
                   COALESCE(SUM(amount_minor) FILTER (WHERE flow = 'OUT'), 0) AS total_out,
                   COALESCE(SUM(CASE WHEN flow = 'IN' THEN amount_minor ELSE -amount_minor END), 0) AS net,
                   COUNT(*) AS line_count
            FROM statement_lines
            WHERE statement_id = :statementId
            GROUP BY currency
            ORDER BY currency
            """;

    private static final String DAILY = """
            SELECT value_date,
                   COALESCE(SUM(amount_minor) FILTER (WHERE flow = 'IN'), 0)  AS total_in,
                   COALESCE(SUM(amount_minor) FILTER (WHERE flow = 'OUT'), 0) AS total_out,
                   COUNT(*) AS line_count
            FROM statement_lines
            WHERE statement_id = :statementId
            GROUP BY value_date
            ORDER BY value_date
            """;

    private final JdbcClient jdbc;

    public StatementTotalsQuery(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CurrencyTotals> totalsFor(UUID statementId) {
        return jdbc.sql(TOTALS)
                .param("statementId", statementId)
                .query(CurrencyTotals.class)
                .list();
    }

    public List<DailyTotals> dailyTotalsFor(UUID statementId) {
        return jdbc.sql(DAILY)
                .param("statementId", statementId)
                .query(DailyTotals.class)
                .list();
    }
}
