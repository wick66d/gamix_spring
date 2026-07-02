package com.wick66d.gamix_spring.events;

public record RegionCreatedEvent(Long id, String name, Long productId, String productName) {
}
