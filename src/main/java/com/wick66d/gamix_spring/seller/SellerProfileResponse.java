package com.wick66d.gamix_spring.seller;

import java.time.Instant;
import java.util.UUID;

public record SellerProfileResponse(
        UUID userId,
        String username,
        SellerOnboardingStatus status,
        Instant createdAt,
        Instant submittedAt,
        Instant verifiedAt,
        Instant rejectedAt,
        Instant suspendedAt,
        String rejectionReason,
        String suspensionReason) {
    public static SellerProfileResponse from(SellerProfile profile) {
        return new SellerProfileResponse(
                profile.getId(),
                profile.getUser().getUsername(),
                profile.getStatus(),
                profile.getCreatedAt(),
                profile.getSubmittedAt(),
                profile.getVerifiedAt(),
                profile.getRejectedAt(),
                profile.getSuspendedAt(),
                profile.getRejectionReason(),
                profile.getSuspensionReason()
        );
    }
}
