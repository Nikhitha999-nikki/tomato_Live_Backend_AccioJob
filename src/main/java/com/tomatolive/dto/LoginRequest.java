package com.tomatolive.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "id is required") String id,
        @NotBlank(message = "password is required") String password
) {}
