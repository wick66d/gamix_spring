package com.wick66d.gamix_spring.search_service.catalog;

import com.wick66d.gamix_spring.global_enums.MarketType;

import java.util.List;

public record CatalogDTO(Long id, Long productId, String productName,
                         List<CategoryDTO> categories, MarketType marketType) { }
