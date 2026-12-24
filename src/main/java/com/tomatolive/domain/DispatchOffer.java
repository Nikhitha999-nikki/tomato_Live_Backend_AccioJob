package com.tomatolive.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "dispatch_offers",
        indexes = {
                @Index(name = "idx_offer_order_status", columnList = "order_id,status"),
                @Index(name = "idx_offer_rider_status", columnList = "rider_id,status")
        },
        uniqueConstraints = @UniqueConstraint(name = "uk_offer_order_rider", columnNames = {"order_id", "rider_id"}))
public class DispatchOffer {
    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "order_id", nullable = false, length = 36)
    private String orderId;

    @Column(name = "rider_id", nullable = false, length = 36)
    private String riderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OfferStatus status = OfferStatus.PENDING;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Version
    private long version;

    protected DispatchOffer() {}

    public DispatchOffer(String id, String orderId, String riderId, Instant expiresAt) {
        this.id = id;
        this.orderId = orderId;
        this.riderId = riderId;
        this.expiresAt = expiresAt;
    }

    public String getId() { return id; }
    public String getOrderId() { return orderId; }
    public String getRiderId() { return riderId; }
    public OfferStatus getStatus() { return status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setStatus(OfferStatus status) { this.status = status; }
}
