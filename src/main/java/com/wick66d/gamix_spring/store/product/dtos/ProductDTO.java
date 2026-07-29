package com.wick66d.gamix_spring.store.product.dtos;

import com.wick66d.gamix_spring.store.category.dtos.CategoryDTO;

import java.util.List;

public record ProductDTO(Long id, String title, List<CategoryDTO> activeCategories) {
}
