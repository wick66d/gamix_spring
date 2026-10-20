package com.wick66d.gamix_spring.seller;

import java.time.Instant;
import java.util.UUID;

public record SellerSuspendedEvent(UUID sellerId, String suspensionReason, Instant suspendedAt) {
}
