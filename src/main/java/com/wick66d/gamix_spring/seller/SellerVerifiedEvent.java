package com.wick66d.gamix_spring.seller;

import java.time.Instant;
import java.util.UUID;

public record SellerVerifiedEvent(UUID sellerId, Instant verifiedAt) {
}
