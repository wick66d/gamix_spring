package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

//    everything an admin needs to decide a dispute, firstRevealedAt answers "did the buyer see the code?"
public record OrderAdminResponse(UUID id,
                                 UUID buyerId,
                                 OrderStatus orderStatus,
                                 PaymentMethod paymentMethod,
                                 Currency currency,
                                 BigDecimal lineTotal,
                                 BigDecimal buyerFee,
                                 BigDecimal commission,
                                 BigDecimal sellerNet,
                                 BigDecimal totalAmount,
                                 Instant createdAt,
                                 Instant paidAt,
                                 Instant acceptBy,
                                 Instant deliverBy,
                                 Instant deliveredAt,
                                 Instant firstRevealedAt,
                                 Instant autoCompleteAt,
                                 Instant completedAt,
                                 Instant disputedAt,
                                 Instant resolvedDisputeAt,
                                 Instant refundStartedAt,
                                 Instant refundedAt,
                                 OrderItemResponse orderItem,
                                 List<OrderStatusChangeResponse> statusHistory) {
}
