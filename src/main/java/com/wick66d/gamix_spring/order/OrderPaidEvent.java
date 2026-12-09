package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderPaidEvent(UUID orderId, UUID sellerId, PaymentMethod paymentMethod, Currency currency,
                             BigDecimal totalAmount,
                             BigDecimal sellerNet, BigDecimal commission, BigDecimal buyerFee) {
}
