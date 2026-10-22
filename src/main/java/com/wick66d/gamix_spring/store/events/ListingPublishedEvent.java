package com.wick66d.gamix_spring.store.events;

import com.wick66d.gamix_spring.store.InventoryStatus;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.ListingType;
import com.wick66d.gamix_spring.store.MarketType;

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
