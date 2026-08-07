package com.wick66d.gamix_spring.store.listing.dtos;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.ListingType;
import com.wick66d.gamix_spring.global_enums.MarketType;

import java.math.BigDecimal;
import java.util.UUID;

public record ListingDTO(Long id, String title, String description, BigDecimal price,
                        int quantityInStock, Long categoryId, String categoryName, ListingStatus status,
                         ListingType listingType, CategoryType categoryType, Long productId,
                        UUID sellerId, String sellerName, String productName, MarketType marketType,
                         Long platformId, String platformName, Long regionId, String regionName)
{

}
