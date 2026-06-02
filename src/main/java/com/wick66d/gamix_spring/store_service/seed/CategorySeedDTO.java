package com.wick66d.gamix_spring.store_service.seed;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;
@Getter
@Setter
public class CategorySeedDTO {
    private Long id;
    private Long productId;
    private String name;
    private CategoryType categoryType;
}
