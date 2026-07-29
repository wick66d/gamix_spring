package com.wick66d.gamix_spring.search.searchProduct;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class NavbarEntry {
    private Long productId;
    private String productName;
    private Long categoryId;
    private String categoryName;
}
