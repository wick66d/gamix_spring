package com.wick66d.gamix_spring.store.events;

import com.wick66d.gamix_spring.store.CategoryType;

public record CategoryUpdatedEvent(Long id,
                                   Long productId,
                                   String name,
                                   CategoryType categoryType) {
}
