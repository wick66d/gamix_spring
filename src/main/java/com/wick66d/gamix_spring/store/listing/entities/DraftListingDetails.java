package com.wick66d.gamix_spring.store.listing.entities;

import com.wick66d.gamix_spring.global_enums.ListingType;

import java.math.BigDecimal;

public record DraftListingDetails(String title,
                                  String titleKey,
                                  String description,
                                  BigDecimal price,
                                  Long quantityInStock,
                                  ListingType listingType) {
}
