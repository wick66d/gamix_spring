package com.wick66d.gamix_spring.events;

public record PlatformUpdatedEvent(Long id, Long productId, String name) {
}
