package com.wick66d.gamix_spring.events;

import java.time.Instant;
import java.util.UUID;

public record SellerRejectedEvent(UUID sellerId, Instant rejectedAt, String rejectionReason) {
}
