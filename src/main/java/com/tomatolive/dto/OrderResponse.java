package com.tomatolive.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.tomatolive.domain.Order;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        String id,
        String customerId,
        String restaurantId,
        String status,
        String paymentStatus,
        BigDecimal total,
        JsonNode items,
        String deliveryAddress,
        String riderId,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrderResponse from(Order order, JsonNode items) {
        return new OrderResponse(order.getId(), order.getCustomerId(), order.getRestaurantId(),
                order.getStatus().name(), order.getPaymentStatus().name(), order.getTotal(),
                items, order.getDeliveryAddress(), order.getRiderId(),
                order.getCreatedAt(), order.getUpdatedAt());
    }
}
