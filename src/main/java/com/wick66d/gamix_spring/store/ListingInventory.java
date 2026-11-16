package com.wick66d.gamix_spring.store;

import java.time.Instant;
import java.util.UUID;

public interface ListingInventory {
    ListingReservation reserve(Long listingId, long quantity, Instant now);

    void release(Long listingId, UUID reservationId, Instant now);

    void consume(Long listingId, UUID reservationId, Instant now);

    boolean isPayable(Long listingId);

}

