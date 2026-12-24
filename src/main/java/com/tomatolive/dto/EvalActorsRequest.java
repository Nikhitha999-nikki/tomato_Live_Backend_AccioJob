package com.tomatolive.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record EvalActorsRequest(
        @NotNull @Min(0) Integer riders,
        @NotNull @Min(0) Integer restaurants,
        @NotNull @Min(0) Integer customers,
        LocationRequest near,
        Integer rider_capacity
) {}
