package com.wick66d.gamix_spring.events;


import com.wick66d.gamix_spring.store_service.product.entities.Product;

public record PlatformCreatedEvent(Long id, String name, Long productId, String productName) {
}
