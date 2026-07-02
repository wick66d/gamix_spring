package com.wick66d.gamix_spring.store_service.region;

import com.wick66d.gamix_spring.store_service.product.entities.Product;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Region {
    @Id
    @GeneratedValue
    private Long id;
    private String name;
    @ManyToOne(fetch = FetchType.LAZY)
    private Product product;

    public Region(String name, Product product) {
    }
}
