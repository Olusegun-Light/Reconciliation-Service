package com.olusegunlight.reconciliation.statement.batch;

import com.olusegunlight.reconciliation.statement.parser.CsvStatementParser;
import org.springframework.batch.infrastructure.item.ItemProcessor;

class CsvRowProcessor implements ItemProcessor<CsvRow, StatementLineRow> {

    @Override
    public StatementLineRow process(CsvRow row) {
        try {
            return new StatementLineRow(row.lineNumber(), CsvStatementParser.toStatementLine(row.fields()));
        } catch (IllegalArgumentException e) {
            throw new InvalidStatementLineException(row.lineNumber(), e.getMessage());
        }
    }
}
