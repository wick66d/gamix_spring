package com.wick66d.gamix_spring.events;

import java.time.Instant;
import java.util.UUID;

public record SellerVerifiedEvent(UUID sellerId, Instant verifiedAt) {
}
