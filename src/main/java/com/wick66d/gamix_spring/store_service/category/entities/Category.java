package com.wick66d.gamix_spring.store_service.category.entities;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import com.wick66d.gamix_spring.store_service.product.entities.Product;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.mapstruct.EnumMapping;

import java.util.List;
import java.util.UUID;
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
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    public Category(String name, CategoryType type, Product product) {
    }

    public Category() {

    }
}
