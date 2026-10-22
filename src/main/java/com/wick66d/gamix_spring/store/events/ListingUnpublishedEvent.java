package com.wick66d.gamix_spring.store.events;


import com.wick66d.gamix_spring.store.UnpublishReason;

public record ListingUnpublishedEvent(Long listingId, UnpublishReason reason) {
}
