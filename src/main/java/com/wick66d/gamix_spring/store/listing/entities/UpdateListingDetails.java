package com.wick66d.gamix_spring.store.listing.entities;

import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.region.Region;

import java.math.BigDecimal;

public record UpdateListingDetails(String title,
                                   String titleKey,
                                   String description,
                                   BigDecimal price,
                                   Long quantityInStock,
                                   Platform platform,
                                   Region region) {
}
