package com.wick66d.gamix_spring.store_service.category.dtos;

import com.wick66d.gamix_spring.global_enums.CategoryType;

import java.util.UUID;

public class CreateCategoryDTO {
    private Long productId;
    private String productName;
    private String name;
    private CategoryType type;
}
