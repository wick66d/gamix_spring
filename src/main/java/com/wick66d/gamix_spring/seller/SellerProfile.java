package com.wick66d.gamix_spring.seller;

import com.wick66d.gamix_spring.identity.entities.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@Table(name = "seller_profiles")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SellerProfile {
    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "onboarding_status", nullable = false, length = 32)
    private SellerOnboardingStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    private Instant submittedAt;

    private Instant verifiedAt;

    private Instant rejectedAt;

    private Instant suspendedAt;

    @Column(name = "suspension_reason", length = 500)
    private String suspensionReason;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(nullable = false)
    @Version
    private Long version;

    public SellerProfile(User user, Instant now) {
        this.user = Objects.requireNonNull(user);
        this.status = SellerOnboardingStatus.DRAFT;
        this.createdAt = Objects.requireNonNull(now);
        this.updatedAt = now;
    }

    public void submitForReview(Instant now) {
        if (status != SellerOnboardingStatus.DRAFT && status != SellerOnboardingStatus.REJECTED) {
            throw new IllegalStateException("Only draft or rejected profiles can submit for review");
        }

        status = SellerOnboardingStatus.PENDING_REVIEW;
        submittedAt = now;
        rejectedAt = null;
        rejectionReason = null;
        suspendedAt = null;
        suspensionReason = null;
        updatedAt = now;
    }

    public void verify(Instant now) {
        requireStatus(SellerOnboardingStatus.PENDING_REVIEW);

        status = SellerOnboardingStatus.VERIFIED;
        verifiedAt = now;
        updatedAt = now;
    }

    public void reject(String reason, Instant now) {
        requireStatus(SellerOnboardingStatus.PENDING_REVIEW);

        if (reason == null || reason.isBlank()) {
            throw new IllegalStateException("A rejection reason is needed");
        }

        status = SellerOnboardingStatus.REJECTED;
        rejectedAt = now;
        rejectionReason = reason;
        updatedAt = now;
    }

    public void suspend(String suspensionReason, Instant now) {
        requireStatus(SellerOnboardingStatus.VERIFIED);

        if (suspensionReason == null || suspensionReason.isBlank()) {
            throw new IllegalStateException("A suspension reason is needed");
        }

        status = SellerOnboardingStatus.SUSPENDED;
        this.suspensionReason = suspensionReason;
        suspendedAt = now;
        updatedAt = now;
    }

    public boolean canSell() {
        return status == SellerOnboardingStatus.VERIFIED;
    }

    private void requireStatus(SellerOnboardingStatus expected) {
        if (status != expected) {
            throw new IllegalStateException("Expected seller status : " + expected + " but was " + status);
        }
    }
}
