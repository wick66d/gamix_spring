package com.wick66d.gamix_spring.store;

import com.wick66d.gamix_spring.global_enums.MarketType;

import java.util.List;

public record ProductSnapshot(
        Long id,
        String name,
        MarketType marketType,
        List<String> keywords,
        List<CategorySnapshot> categories
) {
}
