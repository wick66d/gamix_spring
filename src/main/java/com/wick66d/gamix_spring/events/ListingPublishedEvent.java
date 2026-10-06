package com.wick66d.gamix_spring.events;

import com.wick66d.gamix_spring.global_enums.InventoryStatus;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.ListingType;
import com.wick66d.gamix_spring.global_enums.MarketType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ListingPublishedEvent(Long id, String title, String description, BigDecimal price,
                                    Long quantityInStock, Long categoryId, String categoryName, ListingStatus status,
                                    ListingType listingType, InventoryStatus inventoryStatus,
                                    Long productId,
                                    UUID sellerId, String sellerName, String productName, MarketType marketType,
                                    Long platformId, String platformName, Long regionId, String regionName,
                                    Instant createdAt, Instant lastApprovedAt, Instant lastUpdatedAt,
                                    Instant submittedAt) {
}
