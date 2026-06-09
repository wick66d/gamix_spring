package com.wick66d.gamix_spring.sync_service.snapshotDTOs;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.store_service.category.entities.Category;

import java.util.List;

public record ProductSnapshotDTO (
        Long id,
        String name,
        MarketType marketType,
        List<String> keywords,
        List<CategorySnapshotDTO> categories
)
{
}
