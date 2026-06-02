package com.wick66d.gamix_spring.store_service.product.dtos;

import com.wick66d.gamix_spring.store_service.category.dtos.CategoryDTO;

import java.util.List;
import java.util.UUID;

public class ProductDTO {
    private Long id;
    private String title;
    private List<CategoryDTO> activeCategories;
}
