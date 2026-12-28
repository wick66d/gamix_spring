package com.wick66d.gamix_spring.dispute;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OpenDisputeRequest(@NotNull DisputeReason reason, @NotBlank @Size(max = 2000) String evidence) {
}
