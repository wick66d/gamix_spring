package com.wick66d.gamix_spring.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record BuyNowRequest(@NotNull Long listingId, @NotNull @Positive Long quantity) {
}
