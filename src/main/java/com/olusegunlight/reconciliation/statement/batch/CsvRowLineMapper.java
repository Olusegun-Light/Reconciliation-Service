package com.olusegunlight.reconciliation.statement.batch;

import org.springframework.batch.infrastructure.item.file.LineMapper;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineTokenizer;

class CsvRowLineMapper implements LineMapper<CsvRow> {

    private final DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();

    CsvRowLineMapper() {
        tokenizer.setStrict(false);
    }

    @Override
    public CsvRow mapLine(String line, int lineNumber) {
        return new CsvRow(lineNumber, tokenizer.tokenize(line).getValues());
    }
}
