package com.wick66d.gamix_spring.dispute;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContestDisputeRequest(@NotBlank @Size(max = 2000) String response) {
}
