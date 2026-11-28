package com.wick66d.gamix_spring.order;

import java.time.Instant;
import java.util.UUID;

public record PendingOrderDetails(UUID buyerId,
                                  UUID reservationId,
                                  Instant createdAt,
                                  Instant expiresAt
) {
}
