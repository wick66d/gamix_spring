package com.wick66d.gamix_spring.events;



public record PlatformCreatedEvent(Long id, String name, Long productId, String productName) {
}
