package com.wick66d.gamix_spring.search_service.searchProduct;

import com.wick66d.gamix_spring.global_enums.CategoryType;

import java.util.List;


public record NavbarGroup(CategoryType type, List<NavbarEntry> entryList)
{
}
