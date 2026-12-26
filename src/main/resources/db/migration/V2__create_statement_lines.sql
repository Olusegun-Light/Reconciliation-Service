ALTER TABLE statements
    ADD COLUMN line_count INT NOT NULL DEFAULT 0;

CREATE TABLE statement_lines
(
    id           UUID PRIMARY KEY,
    statement_id UUID         NOT NULL REFERENCES statements (id),
    line_number  INT          NOT NULL,
    bank_line_id VARCHAR(100) NOT NULL,
    value_date   DATE         NOT NULL,
    amount_minor BIGINT       NOT NULL CHECK (amount_minor > 0),
    currency     VARCHAR(3)   NOT NULL,
    flow         VARCHAR(3)   NOT NULL CHECK (flow IN ('IN', 'OUT')),
    reference    VARCHAR(255) NOT NULL,
    narration    VARCHAR(500) NOT NULL,
    CONSTRAINT uq_statement_lines_line UNIQUE (statement_id, line_number)
);
