package com.wick66d.gamix_spring.search.searchListing;

import com.wick66d.gamix_spring.global_enums.InventoryStatus;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.ListingType;
import com.wick66d.gamix_spring.global_enums.MarketType;

import java.math.BigDecimal;
import java.util.UUID;

public record SearchListingDTO(Long id, Long productId, String productName, Long categoryId, String categoryName,
                               UUID sellerId, String sellerName, Long platformId, String platformName, Long regionId,
                               String regionName,
                               String title, String description, BigDecimal price, Long quantityInStock,
                               ListingStatus status, InventoryStatus inventoryStatus, ListingType listingType,
                               MarketType marketType
) {
}
