package com.wick66d.gamix_spring.store.listing.dtos;

import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.ListingType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;


public record CreateListingDTO(@NotNull @Positive Long categoryId, @NotNull @Positive Long productId,
                               @NotBlank @Size(min = 8, max = 120) String title,
                               @NotBlank @Size(min = 8, max = 2000) String description,
                               @NotNull Currency currency,
                               @NotNull @DecimalMin("0.01") BigDecimal price,
                               @Positive Long quantityInStock,
                               @NotNull Long platformId, @NotNull Long regionId,
                               @NotNull ListingType listingType) {

}
