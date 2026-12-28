package com.wick66d.gamix_spring.store.category.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateCategoryDTO(
        @NotBlank(message = "Category name is required")
        @Size(min = 2, max = 100)
        String name
) {
}