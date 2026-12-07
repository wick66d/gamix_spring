package com.wick66d.gamix_spring.payout;

import jakarta.validation.constraints.NotBlank;

public record FailPayoutRequest(@NotBlank String failureReason) {
}
