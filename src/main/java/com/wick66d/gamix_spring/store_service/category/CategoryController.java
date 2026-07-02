package com.wick66d.gamix_spring.store_service.category;

import com.wick66d.gamix_spring.store_service.category.dtos.CategoryDTO;
import com.wick66d.gamix_spring.store_service.category.dtos.CreateCategoryDTO;
import com.wick66d.gamix_spring.store_service.category.entities.Category;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CategoryDTO> createCategory(@RequestBody CreateCategoryDTO dto){
        return ResponseEntity.ok(this.categoryService.createCategory(dto));
    }
}
