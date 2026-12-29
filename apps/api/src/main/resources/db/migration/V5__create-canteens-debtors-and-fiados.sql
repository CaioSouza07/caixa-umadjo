ALTER TABLE transactions
    ALTER COLUMN description TYPE VARCHAR(200),
    ALTER COLUMN description_search TYPE VARCHAR(200);

CREATE TABLE canteens (
    id UUID PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    date DATE NOT NULL,
    received_cents BIGINT NOT NULL DEFAULT 0,
    transaction_id UUID NULL REFERENCES transactions (id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT canteens_received_cents_check CHECK (received_cents >= 0),
    CONSTRAINT canteens_transaction_id_key UNIQUE (transaction_id)
);

CREATE INDEX canteens_date_created_at_idx ON canteens (date DESC, created_at DESC);

CREATE TABLE debtors (
    id UUID PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    name_key VARCHAR(80) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT debtors_name_key_key UNIQUE (name_key)
);

CREATE TABLE fiados (
    id UUID PRIMARY KEY,
    canteen_id UUID NOT NULL REFERENCES canteens (id),
    debtor_id UUID NOT NULL REFERENCES debtors (id),
    description VARCHAR(80) NOT NULL,
    amount_cents BIGINT NOT NULL,
    status VARCHAR(10) NOT NULL,
    resolved_at TIMESTAMPTZ NULL,
    payment_transaction_id UUID NULL REFERENCES transactions (id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fiados_amount_cents_check CHECK (amount_cents > 0),
    CONSTRAINT fiados_status_check CHECK (status IN ('OPEN', 'PAID', 'FORGIVEN')),
    CONSTRAINT fiados_resolved_at_check CHECK ((status = 'OPEN') = (resolved_at IS NULL))
);

CREATE INDEX fiados_debtor_id_status_idx ON fiados (debtor_id, status);
CREATE INDEX fiados_canteen_id_idx ON fiados (canteen_id);
CREATE INDEX fiados_payment_transaction_id_idx ON fiados (payment_transaction_id);
