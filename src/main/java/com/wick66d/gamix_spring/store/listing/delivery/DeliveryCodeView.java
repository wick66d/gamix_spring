package com.wick66d.gamix_spring.store.listing.delivery;

import java.time.Instant;
import java.util.UUID;

public record DeliveryCodeView(UUID id, DeliveryCodeStatus status, Instant createdAt, Instant deliveredAt) {
}
