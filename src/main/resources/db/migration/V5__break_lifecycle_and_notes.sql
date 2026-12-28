ALTER TABLE breaks DROP CONSTRAINT breaks_status_check;
ALTER TABLE breaks
    ADD CONSTRAINT breaks_status_check CHECK (status IN ('OPEN', 'INVESTIGATING', 'RESOLVED'));

ALTER TABLE breaks
    ADD COLUMN assigned_to VARCHAR(100);
ALTER TABLE breaks
    ADD COLUMN resolution VARCHAR(500);
ALTER TABLE breaks
    ADD COLUMN resolved_by VARCHAR(100);
ALTER TABLE breaks
    ADD COLUMN resolved_at TIMESTAMPTZ;
ALTER TABLE breaks
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE breaks
    ADD CONSTRAINT breaks_resolved_has_details CHECK (
        status <> 'RESOLVED' OR (resolution IS NOT NULL AND resolved_by IS NOT NULL AND resolved_at IS NOT NULL)
        );

CREATE TABLE break_notes
(
    id         UUID PRIMARY KEY,
    break_id   UUID          NOT NULL REFERENCES breaks (id),
    author     VARCHAR(100)  NOT NULL,
    body       VARCHAR(1000) NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL
);

CREATE INDEX break_notes_break_idx ON break_notes (break_id);
