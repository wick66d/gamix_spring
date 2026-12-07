package com.wick66d.gamix_spring.payout;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record StartPayoutRequest(@NotNull @Positive BigDecimal amount) {
}
