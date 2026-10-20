package com.wick66d.gamix_spring.store;


public record PlatformCreatedEvent(Long id, String name, Long productId, String productName) {
}
