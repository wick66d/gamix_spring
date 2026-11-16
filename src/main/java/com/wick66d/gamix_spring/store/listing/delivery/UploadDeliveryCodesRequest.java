package com.wick66d.gamix_spring.store.listing.delivery;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UploadDeliveryCodesRequest(@NotEmpty @Size(max = 500) List<@NotBlank @Size(max = 500) String> codes) {
}
