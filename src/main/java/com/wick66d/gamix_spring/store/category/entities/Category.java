package com.wick66d.gamix_spring.store.category.entities;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.store.product.entities.Product;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Category {
    @Id
    @GeneratedValue
    private Long id;
    private String name;
    @Enumerated(EnumType.STRING)
    private CategoryType categoryType;
    @Setter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "product_id",
            nullable = false,
            updatable = false
    )
    private Product product;

    public Category(String name, CategoryType type, Product product) {
        this.name = name;
        this.categoryType = type;
        this.product = product;
    }

    protected Category() {

    }
}
