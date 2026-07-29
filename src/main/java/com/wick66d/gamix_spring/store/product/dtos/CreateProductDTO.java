package com.wick66d.gamix_spring.store.product.dtos;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.store.category.entities.Category;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateProductDTO(String title, MarketType marketType, List<String> searchKeywords, @NotNull List<Category> availableCategories) {
}
