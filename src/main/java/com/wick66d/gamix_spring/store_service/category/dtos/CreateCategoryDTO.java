package com.wick66d.gamix_spring.store_service.category.dtos;

import com.wick66d.gamix_spring.global_enums.CategoryType;

public record CreateCategoryDTO(Long productId,
                                String name,
                                CategoryType type) {

}
