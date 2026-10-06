package com.wick66d.gamix_spring.events;

import com.wick66d.gamix_spring.global_enums.CategoryType;

public record CategoryUpdatedEvent(Long id,
                                   Long productId,
                                   String name,
                                   CategoryType categoryType) {
}
