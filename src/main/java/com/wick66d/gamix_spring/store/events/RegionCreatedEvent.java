package com.wick66d.gamix_spring.store.events;

public record RegionCreatedEvent(Long id, String name, Long productId, String productName) {
}
