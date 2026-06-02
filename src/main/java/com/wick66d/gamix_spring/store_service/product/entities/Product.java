package com.wick66d.gamix_spring.store_service.product.entities;

import com.wick66d.gamix_spring.store_service.category.entities.Category;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;
@Entity
@Getter
@Setter
public class Product {
    @Id
    private Long id;
    private String name;
    private String keyWords;
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Category> categories;
}
