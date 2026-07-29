package com.wick66d.gamix_spring.store.seed;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CategorySeedDTO {
    private Long id;
    private Long productId;
    private String name;
    private CategoryType categoryType;
}
