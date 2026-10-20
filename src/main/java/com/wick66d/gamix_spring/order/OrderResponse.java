package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.global_enums.Currency;
import com.wick66d.gamix_spring.global_enums.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID buyerId,
        OrderStatus orderStatus,
        Currency currency,
        BigDecimal platformFeeAmount,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant expiresAt,
        Instant completedAt,
        OrderItemResponse orderItem
) {
}
