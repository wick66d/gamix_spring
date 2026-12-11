package com.wick66d.gamix_spring.order;

public enum OrderStatus {
    PENDING_PAYMENT,
    PROCESSING_PAYMENT,
    CONFIRMED,
    IN_FULFILLMENT,
    DELIVERED,
    COMPLETED,
    EXPIRED,
    CANCELLED,

    //dispute
    DISPUTED,
    REFUND_PENDING,
    REFUNDED
}
