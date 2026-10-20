package com.wick66d.gamix_spring.store.category.dtos;

import com.wick66d.gamix_spring.store.CategoryType;

public record CategoryDTO(Long id,
                          Long productId,
                          String productName,
                          String name,
                          CategoryType categoryType) {
}

