package com.wick66d.gamix_spring.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PendingOrderDetails(UUID buyerId,
                                  UUID reservationId,
                                  BigDecimal platformFeeAmount,
                                  Instant createdAt,
                                  Instant expiresAt
) {
}
