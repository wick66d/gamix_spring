package com.wick66d.gamix_spring.search.searchCategory;

import com.wick66d.gamix_spring.store.CategoryType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SearchCategory {
    private Long id;
    private String name;
    private CategoryType categoryType;
}
