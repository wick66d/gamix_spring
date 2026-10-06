package com.wick66d.gamix_spring.store.product.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateProductDTO(@Size(min = 2, max = 120) @Pattern(regexp = "(?s).*\\S.*",
        message = "Product name cannot be blank") String name,
                               @Size(max = 20) List<@NotBlank(message = "A keyword cannot be blank")
                               @Size(max = 50) String> searchKeywords) {
}