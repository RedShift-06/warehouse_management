-- task 5: exit requests, lines and picking list
-- client_id, product_id, lot_id, appointment_id, truck_id: FKs added later when the other modules are merged

CREATE TABLE exit_requests (
    id             UUID PRIMARY KEY,
    client_id      UUID         NOT NULL,
    requested_date DATE         NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    appointment_id UUID,
    truck_id       UUID,
    notes          VARCHAR(500),
    created_at     TIMESTAMP    NOT NULL,
    updated_at     TIMESTAMP    NOT NULL
);

CREATE INDEX idx_exit_requests_client ON exit_requests (client_id);
CREATE INDEX idx_exit_requests_status ON exit_requests (status);

CREATE TABLE exit_request_lines (
    id                UUID PRIMARY KEY,
    exit_request_id   UUID NOT NULL REFERENCES exit_requests (id) ON DELETE CASCADE,
    product_id        UUID NOT NULL,
    requested_pallets INT  NOT NULL CHECK (requested_pallets > 0)
);

CREATE TABLE picking_lines (
    id              UUID PRIMARY KEY,
    exit_request_id UUID        NOT NULL REFERENCES exit_requests (id) ON DELETE CASCADE,
    product_id      UUID        NOT NULL,
    lot_id          UUID        NOT NULL,
    lot_number      VARCHAR(60) NOT NULL,
    location_code   VARCHAR(30),
    expiry_date     DATE        NOT NULL,
    pallets         INT         NOT NULL CHECK (pallets > 0),
    picked          BOOLEAN     NOT NULL DEFAULT FALSE,
    anomaly         VARCHAR(255)
);

CREATE INDEX idx_picking_lines_request ON picking_lines (exit_request_id);
