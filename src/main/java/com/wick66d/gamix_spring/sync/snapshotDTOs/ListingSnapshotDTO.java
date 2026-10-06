package com.wick66d.gamix_spring.sync.snapshotDTOs;

import com.wick66d.gamix_spring.global_enums.*;

import java.math.BigDecimal;
import java.util.UUID;

public record ListingSnapshotDTO(
        Long id,
        Long productId,
        String productName,
        Long categoryId,
        String categoryName,
        UUID sellerId,
        String sellerName,
        Long platformId,
        String platformName,
        Long regionId,
        String regionName,
        String title,
        String description,
        BigDecimal price,
        Long quantityInStock,
        ListingType listingType,
        ListingStatus status,
        InventoryStatus inventoryStatus,
        CategoryType categoryType,
        MarketType marketType
)
{
}
