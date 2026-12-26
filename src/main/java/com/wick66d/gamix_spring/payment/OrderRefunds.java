package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.order.RefundDecision;

import java.util.UUID;

public interface OrderRefunds {
    RefundResponse startRefund(UUID orderId, UUID idempotencyKey, RefundDecision decision);
}
