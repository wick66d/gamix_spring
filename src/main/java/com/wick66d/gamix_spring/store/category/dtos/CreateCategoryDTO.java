package com.wick66d.gamix_spring.store.category.dtos;

import com.wick66d.gamix_spring.store.CategoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateCategoryDTO(
        @NotNull(message = "Product id is required")
        @Positive
        Long productId,

        @NotBlank(message = "Category name is required")
        @Size(min = 2, max = 100)
        String name,

        @NotNull(message = "Category type is required")
        CategoryType type
) {
}