package com.wick66d.gamix_spring.store.category.dtos;

import com.wick66d.gamix_spring.store.CategoryType;

public record CreateCategoryDTO(Long productId,
                                String name,
                                CategoryType type) {

}
