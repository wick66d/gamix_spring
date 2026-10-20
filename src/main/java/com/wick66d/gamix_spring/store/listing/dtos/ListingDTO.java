package com.wick66d.gamix_spring.store.listing.dtos;

import com.wick66d.gamix_spring.global_enums.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ListingDTO(Long id, String title, String description, BigDecimal price,
                         Long quantityInStock, Long categoryId, String categoryName, ListingStatus status,
                         ListingType listingType, InventoryStatus inventoryStatus, CategoryType categoryType,
                         Long productId,
                         UUID sellerId, String sellerName, String productName, MarketType marketType,
                         Long platformId, String platformName, Long regionId, String regionName, Instant createdAt,
                         Instant lastApprovedAt, Instant lastUpdatedAt,
                         Instant lastSubmittedAt, Instant lastPausedAt, String pauseReason,
                         Instant lastRejectedAt, String lastRejectionReason, Instant lastDeletedAt) {

}
