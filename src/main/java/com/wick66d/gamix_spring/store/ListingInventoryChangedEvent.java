package com.wick66d.gamix_spring.store;

public record ListingInventoryChangedEvent(Long listingId,
                                           Long quantityInStock,
                                           InventoryStatus inventoryStatus) {
}
