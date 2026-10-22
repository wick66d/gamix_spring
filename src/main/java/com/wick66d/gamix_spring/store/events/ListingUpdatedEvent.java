package com.wick66d.gamix_spring.store.events;

import com.wick66d.gamix_spring.store.InventoryStatus;
import com.wick66d.gamix_spring.store.MarketType;

import java.math.BigDecimal;

public record ListingUpdatedEvent(
        Long id,

        String title,
        String description,
        BigDecimal price,
        Long quantityInStock,

        Long platformId,
        String platformName,

        Long regionId,
        String regionName,
        InventoryStatus inventoryStatus,
        MarketType marketType
) {
}
