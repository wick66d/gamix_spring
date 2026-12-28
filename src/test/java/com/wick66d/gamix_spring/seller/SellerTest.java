package com.wick66d.gamix_spring.seller;

import com.wick66d.gamix_spring.identity.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class SellerTest {
    private static final Instant CREATED_AT = Instant.parse("2026-08-25T02:34:00Z");
    private SellerProfile sellerProfile;
    private User user;

    @BeforeEach
    void setUp() {
        user = createUser();
        sellerProfile = new SellerProfile(user, CREATED_AT);
    }

    @Test
    void newProfileStartsAsDraft() {
        assertEquals(SellerOnboardingStatus.DRAFT, sellerProfile.getStatus());
        assertEquals(CREATED_AT, sellerProfile.getCreatedAt());
        assertEquals(CREATED_AT, sellerProfile.getUpdatedAt());
        assertSame(user, sellerProfile.getUser());

        assertNull(sellerProfile.getSubmittedAt());
        assertNull(sellerProfile.getSuspendedAt());
        assertNull(sellerProfile.getRejectedAt());
        assertNull(sellerProfile.getVerifiedAt());

        assertFalse(sellerProfile.canSell());
    }

    @Test
    void draftProfileCanSubmitForReview() {
        Instant submittedAt = Instant.parse("2026-08-25T02:44:00Z");
        sellerProfile.submitForReview(submittedAt);

        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, sellerProfile.getStatus());
        assertEquals(submittedAt, sellerProfile.getSubmittedAt());
        assertEquals(submittedAt, sellerProfile.getUpdatedAt());

        assertFalse(sellerProfile.canSell());
    }

    @Test
    void pendingReviewCanBeVerified() {
        Instant submittedAt = Instant.parse("2026-08-25T02:44:00Z");
        sellerProfile.submitForReview(submittedAt);

        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, sellerProfile.getStatus());
        assertEquals(submittedAt, sellerProfile.getSubmittedAt());
        assertEquals(submittedAt, sellerProfile.getUpdatedAt());

        Instant verifiedAt = Instant.parse("2026-08-29T21:30:00Z");
        sellerProfile.verify(verifiedAt);

        assertEquals(SellerOnboardingStatus.VERIFIED, sellerProfile.getStatus());
        assertEquals(verifiedAt, sellerProfile.getVerifiedAt());
        assertEquals(verifiedAt, sellerProfile.getUpdatedAt());
        assertTrue(sellerProfile.canSell());
    }

    @Test
    void pendingForReviewCanBeRejected() {
        String reason = "Missing required info";
        Instant rejectedAt = Instant.parse("2026-08-27T12:10:00Z");
        sellerProfile.submitForReview(Instant.parse("2026-08-27T12:02:00Z"));
        sellerProfile.reject(reason, rejectedAt);

        assertEquals(reason, sellerProfile.getRejectionReason());
        assertEquals(rejectedAt, sellerProfile.getRejectedAt());
    }

    @Test
    void rejectedProfileCanBeResubmitted() {
        sellerProfile.submitForReview(Instant.parse("2026-08-27T12:02:00Z"));
        sellerProfile.reject("Missing required info", Instant.parse("2026-08-27T12:03:00Z"));

        Instant resubmittedAt = Instant.parse("2026-08-27T12:04:00Z");

        sellerProfile.submitForReview(resubmittedAt);

        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, sellerProfile.getStatus());
        assertEquals(resubmittedAt, sellerProfile.getSubmittedAt());
        assertEquals(resubmittedAt, sellerProfile.getUpdatedAt());

        assertNull(sellerProfile.getRejectedAt());
        assertNull(sellerProfile.getRejectionReason());
    }

    @Test
    void verifiedProfileCanBeSuspended() {
        sellerProfile.submitForReview(Instant.parse("2026-08-27T12:02:00Z"));
        sellerProfile.verify(Instant.parse("2026-08-27T12:05:00Z"));

        Instant suspendedAt = Instant.parse("2026-08-27T12:06:00Z");
        String reason = "Fraudulent activity";
        sellerProfile.suspend(reason, suspendedAt);

        assertEquals(SellerOnboardingStatus.SUSPENDED, sellerProfile.getStatus());
        assertEquals(reason, sellerProfile.getSuspensionReason());
        assertEquals(suspendedAt, sellerProfile.getSuspendedAt());

        assertFalse(sellerProfile.canSell());
    }

    @Test
    void onlyVerifiedCanSell() {
        assertFalse(sellerProfile.canSell());

        sellerProfile.submitForReview(Instant.parse("2026-08-27T12:05:50Z"));
        assertFalse(sellerProfile.canSell());

        sellerProfile.reject("Fraudulent", Instant.parse("2026-08-27T12:06:00Z"));
        assertFalse(sellerProfile.canSell());

        sellerProfile.submitForReview(Instant.parse("2026-08-27T12:06:30Z"));
        assertFalse(sellerProfile.canSell());


        sellerProfile.verify(Instant.parse("2026-08-27T12:07:00Z"));
        assertTrue(sellerProfile.canSell());

        sellerProfile.suspend("Fraudulent", Instant.parse("2026-08-27T12:08:00Z"));
        assertFalse(sellerProfile.canSell());

    }

    @Test
    void draftProfileCannotBeVerifiedDirectly() {
        Instant now = Instant.parse("2026-08-27T12:08:00Z");

        assertThrows(IllegalStateException.class,
                () -> sellerProfile.verify(now));

        assertEquals(SellerOnboardingStatus.DRAFT, sellerProfile.getStatus());
        assertNull(sellerProfile.getVerifiedAt());
        assertFalse(sellerProfile.canSell());
    }

    @Test
    void draftProfileCannotBeSuspended() {
        assertThrows(IllegalStateException.class, () -> sellerProfile.suspend(
                "Fraudulent activity", Instant.parse("2026-08-27T12:08:00Z")));

        assertEquals(SellerOnboardingStatus.DRAFT, sellerProfile.getStatus());
    }

    @Test
    void draftProfileCannotBeRejected() {
        assertThrows(IllegalStateException.class, () -> sellerProfile.reject(
                "Not fully covered activity", Instant.parse("2026-08-27T12:08:00Z")));

        assertEquals(SellerOnboardingStatus.DRAFT, sellerProfile.getStatus());
    }

    @Test
    void rejectionRequiresAReason() {
        sellerProfile.submitForReview(Instant.parse("2026-08-27T12:08:00Z"));

        assertThrows(
                IllegalStateException.class,
                () -> sellerProfile.reject(" ", Instant.parse("2026-08-27T12:09:00Z"))
        );

        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, sellerProfile.getStatus());
        assertNull(sellerProfile.getRejectedAt());
    }

    @Test
    void suspensionRequiresAReason() {
        sellerProfile.submitForReview(Instant.parse("2026-08-27T12:08:00Z"));
        sellerProfile.verify(Instant.parse("2026-08-27T12:08:30Z"));

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> sellerProfile.suspend(" ", Instant.parse("2026-08-27T12:09:00Z"))
        );

        assertEquals("A suspension reason is needed", ex.getMessage());
        assertEquals(SellerOnboardingStatus.VERIFIED, sellerProfile.getStatus());
        assertNull(sellerProfile.getSuspendedAt());
    }

    private User createUser() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("testUser");
        user.setEmail("testUser@test.com");

        return user;
    }
}
