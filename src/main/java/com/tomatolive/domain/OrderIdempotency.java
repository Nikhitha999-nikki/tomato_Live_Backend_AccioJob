package com.tomatolive.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "order_idempotency",
        uniqueConstraints = @UniqueConstraint(name = "uk_idempotency_key", columnNames = "idempotency_key"))
public class OrderIdempotency {
    @Id
    @Column(name = "idempotency_key", length = 128)
    private String idempotencyKey;

    @Column(name = "order_id", nullable = false, length = 36)
    private String orderId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected OrderIdempotency() {}

    public OrderIdempotency(String idempotencyKey, String orderId) {
        this.idempotencyKey = idempotencyKey;
        this.orderId = orderId;
    }

    public String getIdempotencyKey() { return idempotencyKey; }
    public String getOrderId() { return orderId; }
}
