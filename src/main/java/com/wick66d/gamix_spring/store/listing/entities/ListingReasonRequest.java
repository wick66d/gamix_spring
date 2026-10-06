package com.wick66d.gamix_spring.store.listing.entities;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ListingReasonRequest(@NotBlank @Size(max = 500) String reason) {
}
