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

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "orders",
        indexes = {
                @Index(name = "idx_order_customer", columnList = "customer_id"),
                @Index(name = "idx_order_status", columnList = "status")
        },
        uniqueConstraints = @UniqueConstraint(name = "uk_order_payment", columnNames = "payment_event_id"))
public class Order {
    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "customer_id", nullable = false, length = 36)
    private String customerId;

    @Column(name = "restaurant_id", nullable = false, length = 36)
    private String restaurantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PLACED;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(name = "rider_id", length = 36)
    private String riderId;

    @Column(name = "items_json", columnDefinition = "TEXT")
    private String itemsJson = "[]";

    @Column(name = "delivery_address")
    private String deliveryAddress;

    @Column(name = "restaurant_lat")
    private Double restaurantLat;

    @Column(name = "restaurant_lng")
    private Double restaurantLng;

    @Column(name = "delivery_lat")
    private Double deliveryLat;

    @Column(name = "delivery_lng")
    private Double deliveryLng;

    @Column(name = "eta_seconds")
    private Integer etaSeconds;

    @Column(name = "payment_event_id", length = 64)
    private String paymentEventId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Version
    private long version;

    protected Order() {}

    public Order(String id, String customerId, String restaurantId, BigDecimal total) {
        this.id = id;
        this.customerId = customerId;
        this.restaurantId = restaurantId;
        this.total = total;
    }

    public void setStatus(OrderStatus status) { this.status = status; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public void setRiderId(String riderId) { this.riderId = riderId; }
    public void setPaymentEventId(String paymentEventId) { this.paymentEventId = paymentEventId; }
    public void setItemsJson(String itemsJson) { this.itemsJson = itemsJson; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }
    public void setRestaurantLocation(Double lat, Double lng) {
        this.restaurantLat = lat;
        this.restaurantLng = lng;
    }
    public void setDeliveryLocation(Double lat, Double lng) {
        this.deliveryLat = lat;
        this.deliveryLng = lng;
    }
    public void setEtaSeconds(Integer etaSeconds) { this.etaSeconds = etaSeconds; }
    public void touch() { this.updatedAt = Instant.now(); }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getRestaurantId() { return restaurantId; }
    public OrderStatus getStatus() { return status; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public BigDecimal getTotal() { return total; }
    public String getRiderId() { return riderId; }
    public String getItemsJson() { return itemsJson; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public Double getRestaurantLat() { return restaurantLat; }
    public Double getRestaurantLng() { return restaurantLng; }
    public Double getDeliveryLat() { return deliveryLat; }
    public Double getDeliveryLng() { return deliveryLng; }
    public Integer getEtaSeconds() { return etaSeconds; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
