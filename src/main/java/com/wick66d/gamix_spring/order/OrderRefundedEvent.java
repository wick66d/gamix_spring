package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderRefundedEvent(UUID orderId, UUID buyerId, UUID sellerId,
                                 PaymentMethod paymentMethod, boolean wasCompleted,
                                 Currency currency, BigDecimal totalAmount, BigDecimal sellerNet,
                                 BigDecimal commission, BigDecimal buyerFee) {
}
