ALTER TABLE breaks ADD COLUMN aged_alerted_at TIMESTAMPTZ;

CREATE INDEX breaks_unresolved_idx ON breaks (opened_at) WHERE status <> 'RESOLVED';
