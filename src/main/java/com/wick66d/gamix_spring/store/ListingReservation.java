package com.wick66d.gamix_spring.store;

import java.math.BigDecimal;
import java.util.UUID;

public record ListingReservation(
        UUID reservationId,
        Long listingId, String title,
        UUID sellerId, String sellerName,
        Long productId, String productName,
        Long categoryId, String categoryName,
        Long platformId, String platformName,
        Long regionId, String regionName,
        ListingType listingType,
        BigDecimal unitPrice
) {

}


