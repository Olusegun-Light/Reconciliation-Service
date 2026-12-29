-- 1. Move the existing table out of the way (index names are unique per schema, so rename them too)
ALTER TABLE ledger_lines RENAME TO ledger_lines_old;
ALTER INDEX ledger_lines_pkey RENAME TO ledger_lines_old_pkey;
ALTER INDEX uq_ledger_lines_entry RENAME TO uq_ledger_lines_old_entry;
ALTER INDEX ledger_lines_posted_on_idx RENAME TO ledger_lines_old_posted_on_idx;

-- 2. The new parent table: same columns, partitioned by month of posted_on
CREATE TABLE ledger_lines (
                              id                UUID         NOT NULL,
                              entry_id          VARCHAR(64)  NOT NULL,
                              posted_on         DATE         NOT NULL,
                              amount_minor      BIGINT       NOT NULL CHECK (amount_minor > 0),
                              currency          VARCHAR(3)   NOT NULL,
                              flow              VARCHAR(3)   NOT NULL CHECK (flow IN ('IN', 'OUT')),
                              reference         VARCHAR(100),
                              received_at       TIMESTAMPTZ  NOT NULL,
                              claimed_by_run_id UUID REFERENCES reconciliation_runs (id),
                              CONSTRAINT ledger_lines_pkey PRIMARY KEY (id, posted_on),
                              CONSTRAINT uq_ledger_lines_entry UNIQUE (entry_id, posted_on)
) PARTITION BY RANGE (posted_on);

CREATE INDEX ledger_lines_posted_on_idx ON ledger_lines (posted_on);

-- 3. A catch-all for dates with no monthly partition yet
CREATE TABLE ledger_lines_default PARTITION OF ledger_lines DEFAULT;

-- 4. One function that creates a month's partition; the app's maintenance job calls it too
CREATE FUNCTION create_ledger_lines_partition(month DATE) RETURNS TEXT AS $$
DECLARE
first_day DATE := date_trunc('month', month)::DATE;
    name      TEXT := 'ledger_lines_' || to_char(first_day, 'YYYY_MM');
BEGIN
EXECUTE format('CREATE TABLE IF NOT EXISTS %I PARTITION OF ledger_lines FOR VALUES FROM (%L) TO (%L)',
               name, first_day, (first_day + INTERVAL '1 month')::DATE);
RETURN name;
END;
$$ LANGUAGE plpgsql;

-- 5. Partitions for every month that has data, up to two months ahead
DO $$
DECLARE
month DATE := date_trunc('month', COALESCE((SELECT min(posted_on) FROM ledger_lines_old), current_date))::DATE;
BEGIN
    WHILE month <= date_trunc('month', current_date + INTERVAL '2 months') LOOP
        PERFORM create_ledger_lines_partition(month);
month := (month + INTERVAL '1 month')::DATE;
END LOOP;
END;
$$;

-- 6. Copy the rows across (each lands in its month's partition), then drop the old table
INSERT INTO ledger_lines (id, entry_id, posted_on, amount_minor, currency, flow, reference, received_at,
                          claimed_by_run_id)
SELECT id, entry_id, posted_on, amount_minor, currency, flow, reference, received_at, claimed_by_run_id
FROM ledger_lines_old;

DROP TABLE ledger_lines_old;
