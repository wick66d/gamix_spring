package com.wick66d.gamix_spring.search_service.searchProduct.searchCategory;

import com.wick66d.gamix_spring.global_enums.CategoryType;

public record SearchCategoryDTO(
        Long id,
        String name,
        CategoryType categoryType)
{
}
