package com.wick66d.gamix_spring.store.product.entities;

import com.wick66d.gamix_spring.exception.CategoryMismatchException;
import com.wick66d.gamix_spring.exception.CategoryNotSupportedException;
import com.wick66d.gamix_spring.exception.DuplicateCategoryException;
import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.store.category.entities.Category;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Getter
@NoArgsConstructor
public class Product {
    @Id
    @GeneratedValue
    private Long id;
    private String name;
    @Enumerated(EnumType.STRING)
    private MarketType marketType;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> keywords;
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<Category> categories = new ArrayList<>();

    public Product(String name, MarketType marketType, List<String> keywords) {
        this.name = name;
        this.marketType = marketType;
        this.keywords = keywords;
    }

    public boolean updateDetails(String newName, List<String> newKeywords) {
        boolean changed = false;

        if (newName != null && !newName.equals(name)) {
            name = newName;
            changed = true;
        }

        if (newKeywords != null && !Objects.equals(keywords, newKeywords)) {
            keywords = new ArrayList<>(newKeywords);
            changed = true;
        }

        return changed;
    }

    public Category addCategory(String name, CategoryType categoryType) {
        if (!marketType.getAllowedCategories().contains(categoryType)) {
            throw new CategoryNotSupportedException("Category type is not supported by this product");
        }

        boolean duplicate = categories.stream().anyMatch(category -> category.getName().equalsIgnoreCase(name));
        if (duplicate) throw new DuplicateCategoryException("Category already exists for product");

        Category category = new Category(name, categoryType, this);

        categories.add(category);
        return category;
    }

    public void removeCategory(Category category) {
        if (!categories.remove(category)) {
            throw new CategoryMismatchException("Specified category was not found");
        }
    }
}
