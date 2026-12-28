package com.wick66d.gamix_spring.store.region;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateRegionDTO(
        @NotBlank(message = "Region name is required")
        @Size(min = 2, max = 100)
        String name,

        @NotNull(message = "Product id is required")
        @Positive
        Long productId
) {
}