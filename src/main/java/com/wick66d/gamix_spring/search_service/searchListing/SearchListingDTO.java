package com.wick66d.gamix_spring.search_service.searchListing;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.global_enums.ListingType;
import com.wick66d.gamix_spring.global_enums.MarketType;
import jakarta.persistence.Id;

import java.math.BigDecimal;
import java.util.UUID;

public record SearchListingDTO(Long id,String title, String description, UUID sellerId, String sellerName,
                               Long productId, String productName, Long categoryId,
                               String categoryName, CategoryType categoryType, MarketType marketType,
                               BigDecimal price, int quantityInStock, Long platformId, String platformName,
                               Long regionId, Long regionName,
                               ListingType listingType)
{
}
