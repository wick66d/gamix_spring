package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderBuyerResponse(UUID id,
                                 UUID buyerId,
                                 OrderStatus orderStatus,
                                 Currency currency,
                                 BigDecimal lineTotal,
                                 BigDecimal buyerFee,
                                 BigDecimal buyerPercentageRate,
                                 BigDecimal buyerFixedRate,
                                 BigDecimal totalAmount,
                                 Instant createdAt,
                                 Instant expiresAt,
                                 Instant completedAt,
                                 OrderItemResponse orderItem) {
}
