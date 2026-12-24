package com.tomatolive.dto;

import jakarta.validation.constraints.NotBlank;

public record OrderStatusRequest(@NotBlank(message = "status is required") String status) {}
