CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    date DATE NOT NULL,
    description VARCHAR(120) NOT NULL,
    description_search VARCHAR(120) NOT NULL,
    type VARCHAR(10) NOT NULL,
    origin VARCHAR(10) NOT NULL DEFAULT 'MANUAL',
    amount_cents BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT transactions_type_check CHECK (type IN ('IN', 'OUT', 'CANTINA')),
    CONSTRAINT transactions_origin_check CHECK (origin IN ('MANUAL', 'CANTINA', 'FIADO')),
    CONSTRAINT transactions_amount_cents_check CHECK (amount_cents > 0)
);

CREATE INDEX transactions_date_created_at_idx ON transactions (date DESC, created_at DESC);

CREATE TABLE cash_settings (
    id SMALLINT PRIMARY KEY,
    opening_balance_cents BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT cash_settings_single_row_check CHECK (id = 1)
);

INSERT INTO cash_settings (id) VALUES (1);
