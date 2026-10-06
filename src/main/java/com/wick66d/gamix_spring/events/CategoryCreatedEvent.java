package com.wick66d.gamix_spring.events;

import com.wick66d.gamix_spring.global_enums.CategoryType;

public record CategoryCreatedEvent(Long id, String name,
                                   Long productId, CategoryType categoryType) {
}
