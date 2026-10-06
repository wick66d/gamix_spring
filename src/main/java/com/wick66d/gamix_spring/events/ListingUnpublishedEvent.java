package com.wick66d.gamix_spring.events;


public record ListingUnpublishedEvent(Long listingId, UnpublishReason reason) {
}
