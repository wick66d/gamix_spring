package com.wick66d.gamix_spring.store.product.dtos;

import com.wick66d.gamix_spring.store.MarketType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateProductDTO(
        @NotBlank(message = "Product name is required")
        @Size(min = 2, max = 120)
        String name,

        @NotNull(message = "Market type is required")
        MarketType marketType,

        @Size(max = 20)
        List<@NotBlank(message = "A keyword cannot be blank") @Size(max = 50) String> searchKeywords
) {
}