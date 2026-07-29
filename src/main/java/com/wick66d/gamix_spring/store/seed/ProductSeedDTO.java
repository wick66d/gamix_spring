package com.wick66d.gamix_spring.store.seed;

import com.wick66d.gamix_spring.global_enums.MarketType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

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
