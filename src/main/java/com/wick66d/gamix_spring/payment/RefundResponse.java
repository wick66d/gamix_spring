package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RefundResponse(UUID id, UUID orderId, String provider, String providerRefundId, RefundStatus refundStatus,
                             BigDecimal amount, Currency currency, String failureReason, Instant createdAt) {
    public static RefundResponse from(Refund refund) {
        return new RefundResponse(refund.getId(), refund.getOrderId(), refund.getProvider(), refund.getProviderRefundId(),
                refund.getStatus(), refund.getAmount(), refund.getCurrency(), refund.getFailureReason(), refund.getCreatedAt());
    }
}
