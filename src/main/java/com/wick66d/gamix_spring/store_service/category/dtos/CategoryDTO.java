package com.wick66d.gamix_spring.store_service.category.dtos;

import com.wick66d.gamix_spring.global_enums.CategoryType;

public record CategoryDTO(Long id,
        Long productId,
        String productName,
        String name,
        CategoryType categoryType)
{
}

