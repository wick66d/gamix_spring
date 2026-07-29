package com.wick66d.gamix_spring.store.product.entities;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.store.category.entities.Category;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
@Entity
@Getter
@Setter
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
    private List<Category> categories;

    public Product(String name, MarketType marketType, List<String> keywords, List<Category> categories) {
        this.name = name;
        this.marketType = marketType;
        this.keywords = keywords;
        this.categories = categories;
    }

    public Product() {

    }
}
