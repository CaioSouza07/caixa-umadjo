CREATE TABLE attachments (
    id UUID PRIMARY KEY,
    storage_key VARCHAR(255),
    original_name VARCHAR(150) NOT NULL,
    content_type VARCHAR(50) NOT NULL,
    size_bytes BIGINT NOT NULL,
    archived_in VARCHAR(150),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT attachments_storage_key_key UNIQUE (storage_key),
    CONSTRAINT attachments_size_bytes_check CHECK (size_bytes > 0)
);

ALTER TABLE transactions
    ADD COLUMN receipt_id UUID NULL REFERENCES attachments (id),
    ADD CONSTRAINT transactions_receipt_id_key UNIQUE (receipt_id);
