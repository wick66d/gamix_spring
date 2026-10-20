package com.wick66d.gamix_spring.search.searchProduct.dto;

import com.wick66d.gamix_spring.search.searchCategory.SearchCategoryDTO;
import com.wick66d.gamix_spring.store.MarketType;

import java.util.List;

public record SearchProductDTO(Long id, String name,
                               List<SearchCategoryDTO> categories, MarketType marketType) {
}
