package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderBuyerResponse(UUID id,
                                 UUID buyerId,
                                 OrderStatus orderStatus,
                                 PaymentMethod paymentMethod,
                                 Currency currency,
                                 BigDecimal lineTotal,
                                 BigDecimal buyerFee,
                                 BigDecimal buyerPercentageRate,
                                 BigDecimal buyerFixedRate,
                                 BigDecimal totalAmount,
                                 Instant createdAt,
                                 Instant expiresAt,
                                 Instant paidAt,
                                 Instant acceptBy,
                                 Instant deliverBy,
                                 Instant deliveredAt,
                                 Instant firstRevealedAt,
                                 Instant autoCompleteAt,
                                 Instant completedAt,
                                 Instant disputedAt,
                                 Instant refundedAt,
                                 OrderItemResponse orderItem) {
}
