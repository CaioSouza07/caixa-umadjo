CREATE TABLE attachment_backups (
    id UUID PRIMARY KEY,
    first_month DATE NOT NULL,
    until_month DATE NOT NULL,
    file_name VARCHAR(150) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256 CHAR(64) NOT NULL,
    attachment_count INTEGER NOT NULL,
    transaction_count INTEGER NOT NULL,
    status VARCHAR(10) NOT NULL,
    created_by_name VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT attachment_backups_status_check CHECK (status IN ('READY', 'USED', 'DISCARDED')),
    CONSTRAINT attachment_backups_months_check CHECK (
        EXTRACT(DAY FROM first_month) = 1
        AND EXTRACT(DAY FROM until_month) = 1
        AND first_month <= until_month
    ),
    CONSTRAINT attachment_backups_size_bytes_check CHECK (size_bytes > 0),
    CONSTRAINT attachment_backups_attachment_count_check CHECK (attachment_count > 0),
    CONSTRAINT attachment_backups_transaction_count_check CHECK (transaction_count >= attachment_count)
);

CREATE UNIQUE INDEX attachment_backups_single_ready_idx ON attachment_backups (status) WHERE status = 'READY';

CREATE TABLE attachment_backup_items (
    backup_id UUID NOT NULL REFERENCES attachment_backups (id) ON DELETE CASCADE,
    attachment_id UUID NOT NULL,
    sha256 CHAR(64) NOT NULL,
    PRIMARY KEY (backup_id, attachment_id)
);

CREATE TABLE attachment_cleanups (
    id UUID PRIMARY KEY,
    backup_file_name VARCHAR(150) NOT NULL,
    first_month DATE NOT NULL,
    until_month DATE NOT NULL,
    attachment_count INTEGER NOT NULL,
    bytes_freed BIGINT NOT NULL,
    performed_by_name VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT attachment_cleanups_months_check CHECK (
        EXTRACT(DAY FROM first_month) = 1
        AND EXTRACT(DAY FROM until_month) = 1
        AND first_month <= until_month
    ),
    CONSTRAINT attachment_cleanups_attachment_count_check CHECK (attachment_count >= 0),
    CONSTRAINT attachment_cleanups_bytes_freed_check CHECK (bytes_freed >= 0)
);

CREATE INDEX attachment_cleanups_created_at_idx ON attachment_cleanups (created_at DESC);
