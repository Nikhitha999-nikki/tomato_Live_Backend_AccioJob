package com.tomatolive.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "rider_assignments",
        indexes = @Index(name = "idx_assignment_rider_active", columnList = "rider_id,active"),
        uniqueConstraints = @UniqueConstraint(name = "uk_assignment_order", columnNames = "order_id"))
public class RiderAssignment {
    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "order_id", nullable = false, length = 36)
    private String orderId;

    @Column(name = "rider_id", nullable = false, length = 36)
    private String riderId;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected RiderAssignment() {}

    public RiderAssignment(String id, String orderId, String riderId) {
        this.id = id;
        this.orderId = orderId;
        this.riderId = riderId;
    }

    public String getId() { return id; }
    public String getOrderId() { return orderId; }
    public String getRiderId() { return riderId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
