package com.wick66d.gamix_spring.store_service.seed;

import com.wick66d.gamix_spring.store_service.category.entities.Category;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;
@Getter
@Setter
public class ProductSeedDTO {
    private Long id;
    private String name;
    private String keyWords;
    private List<CategorySeedDTO> categories;
}
