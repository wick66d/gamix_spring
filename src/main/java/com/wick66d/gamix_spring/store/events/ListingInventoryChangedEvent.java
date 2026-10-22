package com.wick66d.gamix_spring.store.events;

import com.wick66d.gamix_spring.store.InventoryStatus;

public record ListingInventoryChangedEvent(Long listingId,
                                           Long quantityInStock,
                                           InventoryStatus inventoryStatus) {
}
