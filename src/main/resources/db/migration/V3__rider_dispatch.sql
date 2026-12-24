CREATE TABLE rider_profiles (
    id VARCHAR(36) PRIMARY KEY,
    capacity INT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE dispatch_offers (
    id VARCHAR(36) PRIMARY KEY,
    order_id VARCHAR(36) NOT NULL,
    rider_id VARCHAR(36) NOT NULL,
    status VARCHAR(20) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_offer_order_rider UNIQUE (order_id, rider_id)
);

CREATE INDEX idx_offer_order_status ON dispatch_offers(order_id, status);
CREATE INDEX idx_offer_rider_status ON dispatch_offers(rider_id, status);

CREATE TABLE rider_assignments (
    id VARCHAR(36) PRIMARY KEY,
    order_id VARCHAR(36) NOT NULL,
    rider_id VARCHAR(36) NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_assignment_order UNIQUE (order_id)
);

CREATE INDEX idx_assignment_rider_active ON rider_assignments(rider_id, active);

ALTER TABLE orders ADD COLUMN restaurant_lat DOUBLE;
ALTER TABLE orders ADD COLUMN restaurant_lng DOUBLE;
