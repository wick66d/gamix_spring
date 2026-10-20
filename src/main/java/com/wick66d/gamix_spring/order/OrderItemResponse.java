package com.wick66d.gamix_spring.order;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        UUID id,
        Long listingId,
        String listingTitle,
        UUID sellerId,
        String sellerName,
        Long productId,
        String productName,
        Long categoryId,
        String categoryName,
        Long platformId,
        String platformName,
        Long regionId,
        String regionName,
        Long quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}
