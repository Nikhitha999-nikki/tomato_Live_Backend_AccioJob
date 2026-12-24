package com.tomatolive.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record CreateOrderRequest(
        @NotBlank(message = "restaurantId is required") String restaurantId,
        @NotEmpty(message = "items must not be empty") List<Object> items,
        @NotNull(message = "total is required") @DecimalMin(value = "0", message = "total must be non-negative") BigDecimal total,
        String deliveryAddress,
        LocationRequest restaurantLocation,
        LocationRequest deliveryLocation
) {}
