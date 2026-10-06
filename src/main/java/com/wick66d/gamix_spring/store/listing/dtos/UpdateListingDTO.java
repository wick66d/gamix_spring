package com.wick66d.gamix_spring.store.listing.dtos;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record UpdateListingDTO(@Size(min = 8, max = 120) @Pattern(regexp = "(?s).*\\S.*", message = "Title cannot be blank") String title,
                               @Size(min = 8, max = 2000) @Pattern(regexp = "(?s).*\\S.*", message = "Description cannot be blank") String description,
                               @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal price,
                               @Positive Long platformId, @Positive Long regionId, @PositiveOrZero Long quantityInStock)
{
}
