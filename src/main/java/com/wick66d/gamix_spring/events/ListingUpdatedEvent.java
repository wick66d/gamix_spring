package com.wick66d.gamix_spring.events;

import com.wick66d.gamix_spring.global_enums.InventoryStatus;
import com.wick66d.gamix_spring.global_enums.MarketType;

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
