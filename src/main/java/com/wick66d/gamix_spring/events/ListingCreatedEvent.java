package com.wick66d.gamix_spring.events;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.ListingType;
import com.wick66d.gamix_spring.global_enums.MarketType;

import java.math.BigDecimal;
import java.util.UUID;

public record ListingCreatedEvent(
        Long id,
        Long productId,
        String productName,
        Long categoryId,
        String categoryName,
//        UUID sellerId,
//        String sellerName,
        String title,
        String description,
        BigDecimal price,
        Integer quantityInStock,
        ListingStatus status,
        ListingType listingType,
        CategoryType categoryType,
        MarketType marketType,
        Long platformId,
        String platformName,
        Long regionId,
        String regionName
) {}
