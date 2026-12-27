CREATE TABLE reconciliation_runs
(
    id            UUID PRIMARY KEY,
    statement_id  UUID        NOT NULL REFERENCES statements (id),
    started_at    TIMESTAMPTZ NOT NULL,
    matched_count INT         NOT NULL,
    break_count   INT         NOT NULL,
    CONSTRAINT uq_runs_statement UNIQUE (statement_id)
);

CREATE TABLE breaks
(
    id                      UUID PRIMARY KEY,
    run_id                  UUID        NOT NULL REFERENCES reconciliation_runs (id),
    kind                    VARCHAR(20) NOT NULL
        CHECK (kind IN ('AMOUNT_MISMATCH', 'DATE_MISMATCH', 'ONLY_IN_BANK', 'ONLY_IN_LEDGER')),
    statement_line_id       UUID REFERENCES statement_lines (id),
    ledger_entry_id         VARCHAR(64),
    amount_difference_minor BIGINT,
    days_apart              INT,
    status                  VARCHAR(20) NOT NULL CHECK (status IN ('OPEN')),
    opened_at               TIMESTAMPTZ NOT NULL,
    CHECK (statement_line_id IS NOT NULL OR ledger_entry_id IS NOT NULL)
);

CREATE INDEX breaks_run_idx ON breaks (run_id);

ALTER TABLE ledger_lines
    ADD COLUMN claimed_by_run_id UUID REFERENCES reconciliation_runs (id);
