package com.wick66d.gamix_spring.search.searchProduct;

import com.wick66d.gamix_spring.store.CategoryType;

import java.util.List;


public record NavbarGroup(CategoryType type, List<NavbarEntry> entryList) {
}
