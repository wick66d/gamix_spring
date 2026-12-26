package com.wick66d.gamix_spring.order;

import java.time.Instant;
import java.util.UUID;

public record OrderStatusChangeResponse(OrderStatus fromStatus,
                                        OrderStatus toStatus,
                                        OrderActorType actorType,
                                        UUID actorId,
                                        String reason,
                                        Instant occurredAt) {
}
