package com.wick66d.gamix_spring.order;

import org.jspecify.annotations.NonNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DeliveryCodeResponse(UUID orderId, List<String> codes, Instant firstRevealedAt) {
    @Override
    public @NonNull String toString() {
        return "codes=[hidden]";
    }
}
