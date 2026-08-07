package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.global_enums.Currency;
import com.wick66d.gamix_spring.global_enums.FulfillmentState;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID buyerId,
        OrderStatus orderStatus,
        PaymentStatus paymentStatus,
        FulfillmentState fulfillmentStatus,
        Currency currency,
        BigDecimal subtotalAmount,
        BigDecimal platformFeeAmount,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant expiresAt,
        Instant completedAt,
        OrderItemResponse orderItem
) {
}
