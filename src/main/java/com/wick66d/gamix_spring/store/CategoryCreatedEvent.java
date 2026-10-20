package com.wick66d.gamix_spring.store;

public record CategoryCreatedEvent(Long id, String name,
                                   Long productId, CategoryType categoryType) {
}
