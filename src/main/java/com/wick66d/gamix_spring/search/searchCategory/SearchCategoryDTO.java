package com.wick66d.gamix_spring.search.searchCategory;

import com.wick66d.gamix_spring.store.CategoryType;

public record SearchCategoryDTO(
        Long id,
        String name,
        CategoryType categoryType) {
}
