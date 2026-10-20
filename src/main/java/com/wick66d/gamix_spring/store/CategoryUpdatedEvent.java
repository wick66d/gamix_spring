package com.wick66d.gamix_spring.store;

public record CategoryUpdatedEvent(Long id,
                                   Long productId,
                                   String name,
                                   CategoryType categoryType) {
}
