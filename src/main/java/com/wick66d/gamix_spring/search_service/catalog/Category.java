package com.wick66d.gamix_spring.search_service.catalog;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;
@Getter
@Setter
public class Category {
    private Long id;
    private String name;
    private CategoryType type;
}
