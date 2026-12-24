package com.tomatolive.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payment_events")
public class PaymentEvent {
    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(name = "order_id", nullable = false, length = 36)
    private String orderId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    protected PaymentEvent() {}

    public PaymentEvent(String id, String eventType, String orderId, BigDecimal amount) {
        this.id = id;
        this.eventType = eventType;
        this.orderId = orderId;
        this.amount = amount;
    }
}
