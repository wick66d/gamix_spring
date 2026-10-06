package com.wick66d.gamix_spring.events;

import com.wick66d.gamix_spring.global_enums.InventoryStatus;

public record ListingInventoryChangedEvent(Long listingId,
                                           Long quantityInStock,
                                           InventoryStatus inventoryStatus) {
}
