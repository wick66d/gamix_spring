package com.wick66d.gamix_spring.store.region;

import com.wick66d.gamix_spring.store.product.entities.Product;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Region {
    @Id
    @GeneratedValue
    private Long id;
    private String name;
    @Setter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "product_id",
            nullable = false,
            updatable = false
    )
    private Product product;

    public Region(String name, Product product) {
        this.name = name;
        this.product = product;
    }
}
