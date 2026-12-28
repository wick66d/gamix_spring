package com.wick66d.gamix_spring.store.platform;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreatePlatformDTO(
        @NotNull(message = "Product id is required")
        @Positive
        Long productId,

        @NotBlank(message = "Platform name is required")
        @Size(min = 2, max = 100)
        String name
) {
}