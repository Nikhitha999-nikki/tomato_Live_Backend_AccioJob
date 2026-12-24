package com.tomatolive.dto;

import jakarta.validation.constraints.NotBlank;

public record SupportRequest(
        @NotBlank(message = "question is required") String question,
        String orderId
) {}
