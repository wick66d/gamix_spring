package com.wick66d.gamix_spring.search_service.searchProduct.searchCategory;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SearchCategory {
    private Long id;
    private String name;
    private CategoryType categoryType;
}
