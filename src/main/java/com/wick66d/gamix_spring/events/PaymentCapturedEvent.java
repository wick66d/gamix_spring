package com.wick66d.gamix_spring.events;

import java.time.Instant;
import java.util.UUID;

public record PaymentCapturedEvent(UUID id, UUID orderId, Instant capturedAt) {
}
