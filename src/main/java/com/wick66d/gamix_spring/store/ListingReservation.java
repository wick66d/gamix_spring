package com.wick66d.gamix_spring.store;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.util.UUID;

public record ListingReservation(
        UUID reservationId,
        Long listingId, String title,
        UUID sellerId, String sellerName,
        Long productId, String productName,
        Long categoryId, String categoryName, CategoryType categoryType,
        Long platformId, String platformName,
        Long regionId, String regionName,
        ListingType listingType,
        Currency currency,
        BigDecimal unitPrice
) {

}


