package com.wick66d.gamix_spring.store.category;

import com.wick66d.gamix_spring.store.category.dtos.CategoryDTO;
import com.wick66d.gamix_spring.store.category.dtos.CreateCategoryDTO;
import com.wick66d.gamix_spring.store.category.dtos.UpdateCategoryDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/categories")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create-category")
    public ResponseEntity<CategoryDTO> createCategory(@RequestBody CreateCategoryDTO dto){
        return ResponseEntity.ok(this.categoryService.createCategory(dto));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-category/{id}")
    public ResponseEntity<CategoryDTO> updateCategory(@PathVariable Long id, @Valid @RequestBody UpdateCategoryDTO dto){
        CategoryDTO updateCategory = categoryService.updateCategory(id, dto);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(updateCategory);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/delete-category/{id}")
    public ResponseEntity<String> deleteCategory(@PathVariable Long id){
        this.categoryService.deleteCategory(id);

        return ResponseEntity.noContent().build();
    }
}
