-- task 5: dashboard alerts (low stock, lots expiring, trucks waiting)

CREATE TABLE alerts (
    id              UUID PRIMARY KEY,
    type            VARCHAR(20)  NOT NULL,
    severity        VARCHAR(10)  NOT NULL,
    message         VARCHAR(500) NOT NULL,
    reference_id    UUID         NOT NULL,
    acknowledged    BOOLEAN      NOT NULL DEFAULT FALSE,
    acknowledged_at TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL,
    updated_at      TIMESTAMP    NOT NULL
);

CREATE INDEX idx_alerts_open ON alerts (acknowledged, type, reference_id);
