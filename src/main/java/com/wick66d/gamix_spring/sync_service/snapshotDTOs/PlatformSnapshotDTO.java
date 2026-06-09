package com.wick66d.gamix_spring.sync_service.snapshotDTOs;

import com.wick66d.gamix_spring.store_service.product.entities.Product;

public record PlatformSnapshotDTO(
         Long id,
         String name,
         Long productId
) {

}
