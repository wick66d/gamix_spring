package com.wick66d.gamix_spring.order;

import java.util.UUID;

public record DisputedOrder(UUID orderId, UUID buyerId, UUID sellerId, boolean delivered, boolean overdue) {
}
