package com.wick66d.gamix_spring.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefundReasonRequest(@NotBlank @Size(max = 1000) String reason) {
}
