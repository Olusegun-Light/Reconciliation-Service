CREATE TABLE ledger_lines
(
    id           UUID PRIMARY KEY,
    entry_id     VARCHAR(64) NOT NULL,
    posted_on    DATE        NOT NULL,
    amount_minor BIGINT      NOT NULL CHECK (amount_minor > 0),
    currency     VARCHAR(3)  NOT NULL,
    flow         VARCHAR(3)  NOT NULL CHECK (flow IN ('IN', 'OUT')),
    reference    VARCHAR(100),
    received_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_ledger_lines_entry UNIQUE (entry_id)
);

CREATE INDEX ledger_lines_posted_on_idx ON ledger_lines (posted_on);
