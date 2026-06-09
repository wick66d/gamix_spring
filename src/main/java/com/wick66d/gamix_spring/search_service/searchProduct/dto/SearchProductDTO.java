package com.wick66d.gamix_spring.search_service.searchProduct.dto;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.search_service.searchProduct.searchCategory.SearchCategoryDTO;

import java.util.List;

public record SearchProductDTO(Long id, String name,
                               List<SearchCategoryDTO> categories, MarketType marketType) { }
