package com.wick66d.gamix_spring.store;

public record CategorySnapshot(Long id,
                               String name,
                               CategoryType categoryType) {
}
