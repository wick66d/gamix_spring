package com.wick66d.gamix_spring.store;

import com.wick66d.gamix_spring.global_enums.CategoryType;

public record CategorySnapshot(Long id,
                               String name,
                               CategoryType categoryType) {
}
