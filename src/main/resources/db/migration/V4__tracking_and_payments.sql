ALTER TABLE orders ADD COLUMN delivery_lat DOUBLE;
ALTER TABLE orders ADD COLUMN delivery_lng DOUBLE;
ALTER TABLE orders ADD COLUMN eta_seconds INT;

CREATE TABLE payment_events (
    id VARCHAR(64) PRIMARY KEY,
    event_type VARCHAR(40) NOT NULL,
    order_id VARCHAR(36) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    received_at TIMESTAMP NOT NULL
);
