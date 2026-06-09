package com.wick66d.gamix_spring.store_service.seed;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.store_service.category.entities.Category;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;
@Getter
@Setter
public class ProductSeedDTO {
    private Long id;
    private String name;
    @Enumerated(EnumType.STRING)
    private MarketType marketType;
    private List<String> keywords;
    private List<CategorySeedDTO> categories;
}
