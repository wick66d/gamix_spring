package com.wick66d.gamix_spring.search_service.catalog;

import com.wick66d.gamix_spring.global_enums.CategoryType;

import java.util.UUID;

public record CategoryDTO(
        Long categoryId,
        String categoryName,
        CategoryType categoryType)
{
}
