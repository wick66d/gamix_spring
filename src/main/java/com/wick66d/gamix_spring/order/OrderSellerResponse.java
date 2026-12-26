package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderSellerResponse(UUID id,
                                  UUID buyerId,
                                  OrderStatus orderStatus,
                                  Currency currency,
                                  BigDecimal lineTotal,
                                  BigDecimal commission,
                                  BigDecimal sellerNet,
                                  BigDecimal sellerPercentageRate,
                                  BigDecimal sellerFixedRate,
                                  BigDecimal totalAmount,
                                  Instant createdAt,
                                  Instant expiresAt,
                                  Instant paidAt,
                                  Instant acceptBy,
                                  Instant deliverBy,
                                  Instant deliveredAt,
                                  Instant autoCompleteAt,
                                  Instant completedAt,
                                  Instant disputedAt,
                                  Instant refundedAt,
                                  OrderItemResponse orderItem
) {
}
