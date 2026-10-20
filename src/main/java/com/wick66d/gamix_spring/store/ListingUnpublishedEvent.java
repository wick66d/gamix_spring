package com.wick66d.gamix_spring.store;


public record ListingUnpublishedEvent(Long listingId, UnpublishReason reason) {
}
