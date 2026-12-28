-- task 5: tariffs and monthly statements
-- client_id: FK added later when the clients table exists (task 2)

CREATE TABLE tariffs (
    id            UUID PRIMARY KEY,
    client_id     UUID           NOT NULL,
    storage_rate  NUMERIC(12, 3) NOT NULL CHECK (storage_rate >= 0),
    handling_rate NUMERIC(12, 3) NOT NULL CHECK (handling_rate >= 0),
    valid_from    DATE           NOT NULL,
    created_at    TIMESTAMP      NOT NULL,
    updated_at    TIMESTAMP      NOT NULL,
    CONSTRAINT uk_tariff_client_date UNIQUE (client_id, valid_from)
);

CREATE TABLE invoices (
    id             UUID PRIMARY KEY,
    client_id      UUID           NOT NULL,
    period_year    INT            NOT NULL,
    period_month   INT            NOT NULL CHECK (period_month BETWEEN 1 AND 12),
    pallet_days    INT            NOT NULL,
    pallets_in     INT            NOT NULL,
    pallets_out    INT            NOT NULL,
    storage_total  NUMERIC(14, 3) NOT NULL,
    handling_total NUMERIC(14, 3) NOT NULL,
    grand_total    NUMERIC(14, 3) NOT NULL,
    status         VARCHAR(10)    NOT NULL,
    paid_at        TIMESTAMP,
    created_at     TIMESTAMP      NOT NULL,
    updated_at     TIMESTAMP      NOT NULL,
    CONSTRAINT uk_invoice_client_period UNIQUE (client_id, period_year, period_month)
);

CREATE INDEX idx_invoices_period ON invoices (period_year, period_month);

CREATE TABLE invoice_lines (
    id          UUID PRIMARY KEY,
    invoice_id  UUID           NOT NULL REFERENCES invoices (id) ON DELETE CASCADE,
    type        VARCHAR(20)    NOT NULL,
    description VARCHAR(100)   NOT NULL,
    quantity    INT            NOT NULL,
    unit_price  NUMERIC(12, 3) NOT NULL,
    amount      NUMERIC(14, 3) NOT NULL
);
