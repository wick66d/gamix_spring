package com.wick66d.gamix_spring.store.events;

import com.wick66d.gamix_spring.store.CategoryType;

public record CategoryCreatedEvent(Long id, String name,
                                   Long productId, CategoryType categoryType) {
}
