CREATE TABLE statements
(
    id          UUID PRIMARY KEY,
    file_name   VARCHAR(255) NOT NULL,
    file_hash   VARCHAR(64)  NOT NULL CHECK (char_length(file_hash) = 64),
    size_bytes  BIGINT       NOT NULL CHECK (size_bytes > 0),
    uploaded_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_statements_file_hash UNIQUE (file_hash)
);
