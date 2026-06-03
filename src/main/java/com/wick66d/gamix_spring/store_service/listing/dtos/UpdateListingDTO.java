package com.wick66d.gamix_spring.store_service.listing.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateListingDTO(@Size(min = 3, max = 100)String title, @Size(max = 1000) String description,
                               @Min(value = 0) @Max(value = 1_000_000) BigDecimal price,
                               Long platformId, Long regionId, @Min(value = 1) Integer quantityInStock)
{
}
