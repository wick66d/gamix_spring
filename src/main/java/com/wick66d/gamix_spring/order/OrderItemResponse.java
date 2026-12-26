package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.store.CategoryType;
import com.wick66d.gamix_spring.store.ListingType;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        UUID id,
        Long listingId,
        String listingTitle,
        ListingType listingType,
        UUID sellerId,
        String sellerName,
        Long productId,
        String productName,
        Long categoryId,
        String categoryName,
        CategoryType categoryType,
        Long platformId,
        String platformName,
        Long regionId,
        String regionName,
        Long quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}
