package com.wick66d.gamix_spring.events;

import java.time.Instant;
import java.util.UUID;

public record PaymentFailedEvent(UUID id, UUID orderId, Instant failedAt) {
}
