package com.wick66d.gamix_spring.store.listing.entities;

import com.wick66d.gamix_spring.exception.InvalidPurchaseQuantityException;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ListingTest {
    @Test
    void reserveStockReducesAvailableQuantity(){
//        Arrange
        Listing listing = activeListing(10L, 1);
//      Act
        listing.reserveStock(3L);

//        Assert
        assertEquals(7L, listing.getQuantityInStock());
        assertEquals(ListingStatus.ACTIVE, listing.getStatus());
    }

    @Test
    void reserveStockMarksListingAsSoldWhenStockReachesZero(){
        //        Arrange
        Listing listing = activeListing(10L, 1);
//      Act
        listing.reserveStock(10L);

//        Assert
        assertEquals(0L, listing.getQuantityInStock());
        assertEquals(ListingStatus.SOLD, listing.getStatus());
    }

    @Test
    void reserveStockRejectsUnavailableQuantity(){
        Listing listing = activeListing(5L, 1);

        assertThrows(InvalidPurchaseQuantityException.class, () -> listing.reserveStock(6L));

        assertEquals(5L, listing.getQuantityInStock());
    }

    @Test
    void releaseStockRestoresSoldListing(){
        Listing listing = activeListing(1L, 1);

        listing.reserveStock(1L);
        listing.releaseStock(1L);

        assertEquals(1L, listing.getQuantityInStock());
        assertEquals(ListingStatus.ACTIVE, listing.getStatus());
    }

private Listing activeListing(long stock, int minimumQuantity){
    Listing listing = new Listing();
    listing.setStatus(ListingStatus.ACTIVE);
    listing.setQuantityInStock(stock);
    listing.setMinimumQuantity(minimumQuantity);
    return listing;
}
}
