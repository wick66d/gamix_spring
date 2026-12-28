package com.wick66d.gamix_spring.store.platform;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePlatformDTO(
        @NotBlank(message = "Platform name is required")
        @Size(min = 2, max = 100)
        String name
) {
}