package com.wick66d.gamix_spring.store;

public record PlatformSnapshot(
        Long id,
        String name,
        Long productId,
        String productName
) {

}
