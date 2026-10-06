package com.wick66d.gamix_spring.seller;

import com.wick66d.gamix_spring.exception.DuplicateSellerException;
import com.wick66d.gamix_spring.exception.UserNotFoundException;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.*;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@Transactional
@Import(SellerOnboardingIntegrationTest.TestClockConfiguration.class)
public class SellerOnboardingIntegrationTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private SellerProfileService sellerProfileService;

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MutableClock testClock;

    private static final UUID USER_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
    private static final UUID SELLER_A_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
    private static final UUID SELLER_B_ID = UUID.fromString("40000000-0000-0000-0000-000000000004");
    private static final UUID SELLER_C_ID = UUID.fromString("50000000-0000-0000-0000-000000000005");

    private static final Instant NOW =
            Instant.parse("2026-08-31T17:50:00Z");

    private void arrangeUser() {
        User seller = new User(
                USER_ID,
                "seller@gamix.test",
                "test-seller",
                "unused-test-password-hash"
        );

        userRepository.save(seller);
    }

    @BeforeEach
    void setUp() {
        testClock.setInstant(NOW);
        arrangeUser();
    }

    @Test
    @WithMockUser(username = "integration-admin", roles = "ADMIN")
    void fullOnboardingWorkflowPersistsVerifiedSeller() {
        createdAndSubmittedProfile();

        sellerProfileService.verifyProfile(USER_ID);

        flushAndClear();

        SellerProfile persistedSellerAfterVerification = sellerProfileRepository.findById(USER_ID).orElseThrow();

        assertEquals(SellerOnboardingStatus.VERIFIED, persistedSellerAfterVerification.getStatus());
        assertEquals(NOW, persistedSellerAfterVerification.getUpdatedAt());
        assertEquals(NOW, persistedSellerAfterVerification.getVerifiedAt());

        assertNull(persistedSellerAfterVerification.getRejectedAt());
        assertNull(persistedSellerAfterVerification.getRejectionReason());
    }

    @Test
    void createProfilePersistsDraftProfileForExistingUser() {
        sellerProfileService.createProfile(USER_ID);

        entityManager.flush();
        entityManager.clear();

        SellerProfile persistedSellerProfile = sellerProfileRepository.findById(USER_ID).orElseThrow();

        assertEquals(SellerOnboardingStatus.DRAFT, persistedSellerProfile.getStatus());
        assertEquals(NOW, persistedSellerProfile.getCreatedAt());

    }

    @Test
    void duplicateSellerProfileIsRejectedWithoutCreatingSecondRow() {
        sellerProfileService.createProfile(USER_ID);
        flushAndClear();

        long countBeforeDuplicateCheck = sellerProfileRepository.count();
        assertThrows(DuplicateSellerException.class, () -> sellerProfileService.createProfile(USER_ID));

        flushAndClear();

        long countAfterDuplicateCheck = sellerProfileRepository.count();

        assertEquals(countBeforeDuplicateCheck, countAfterDuplicateCheck);
        assertEquals(1, countAfterDuplicateCheck);

        SellerProfile persistedProfile = sellerProfileRepository.findById(USER_ID).orElseThrow();

        assertEquals(USER_ID, persistedProfile.getId());
        assertEquals(SellerOnboardingStatus.DRAFT, persistedProfile.getStatus());
    }

    @Test
    void profileCannotBeCreatedForMissingUser() {
        UUID missingUserId = UUID.randomUUID();
        assertThrows(UserNotFoundException.class, () -> sellerProfileService.createProfile(missingUserId));
        assertFalse(sellerProfileRepository.existsById(missingUserId));
    }

    @Test
    @WithMockUser(username = "integration-admin", roles = "ADMIN")
    void rejectedSellerCanCorrectAndResubmitProfile() {
        createdAndSubmittedProfile();

        String rejectionReason = "Invalid credentials";
        sellerProfileService.rejectProfile(USER_ID, rejectionReason);
        flushAndClear();

        SellerProfile persistedRejectedSellerProfile = sellerProfileRepository.findById(USER_ID).orElseThrow();

        assertEquals(SellerOnboardingStatus.REJECTED, persistedRejectedSellerProfile.getStatus());
        assertEquals(NOW, persistedRejectedSellerProfile.getRejectedAt()); //how to do with clock?
        assertEquals(NOW, persistedRejectedSellerProfile.getUpdatedAt());
        assertEquals(rejectionReason, persistedRejectedSellerProfile.getRejectionReason());

        entityManager.clear();

        sellerProfileService.submitForReview(USER_ID);

        flushAndClear();

        SellerProfile resubmittedProfileForReview = sellerProfileRepository.findById(USER_ID).orElseThrow();

        entityManager.clear();

        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, resubmittedProfileForReview.getStatus());
        assertEquals(NOW, resubmittedProfileForReview.getUpdatedAt());
        assertEquals(NOW, resubmittedProfileForReview.getSubmittedAt());
        assertNull(resubmittedProfileForReview.getRejectedAt());
        assertNull(resubmittedProfileForReview.getRejectionReason());
    }

    @Test
    @WithMockUser(username = "integration-admin", roles = "ADMIN")
    void suspensionReasonAndTimestampArePersisted() {
        createdAndSubmittedProfile();

        sellerProfileService.verifyProfile(USER_ID);
        flushAndClear();

        SellerProfile persistedVerifiedSellerProfile = sellerProfileRepository.findById(USER_ID).orElseThrow();
        assertEquals(SellerOnboardingStatus.VERIFIED, persistedVerifiedSellerProfile.getStatus());
        assertEquals(NOW, persistedVerifiedSellerProfile.getVerifiedAt());
        assertEquals(NOW, persistedVerifiedSellerProfile.getUpdatedAt());

        entityManager.clear();

        String suspensionReason = "Fraudulent activity";

        sellerProfileService.suspendProfile(USER_ID, suspensionReason);

        flushAndClear();

        SellerProfile persistedSuspendedSellerProfile = sellerProfileRepository.findById(USER_ID).orElseThrow();

        assertEquals(SellerOnboardingStatus.SUSPENDED, persistedSuspendedSellerProfile.getStatus());
        assertEquals(NOW, persistedSuspendedSellerProfile.getSuspendedAt());
        assertEquals(NOW, persistedSuspendedSellerProfile.getUpdatedAt());
        assertEquals(suspensionReason, persistedSuspendedSellerProfile.getSuspensionReason());
    }


    @Test
    @WithMockUser(username = "integration-admin", roles = "ADMIN")
    void pendingProfilesQueryReturnsOnlyPendingProfilesInSubmissionOrder() {
        User sellerA = new User(
                SELLER_A_ID,
                "sellerA@gamix.test",
                "testA-seller",
                "unusedA-test-password-hash"
        );

        userRepository.save(sellerA);

        User sellerB = new User(
                SELLER_B_ID,
                "sellerB@gamix.test",
                "testB-seller",
                "unusedB-test-password-hash"
        );

        userRepository.save(sellerB);

        User sellerC = new User(
                SELLER_C_ID,
                "sellerC@gamix.test",
                "testC-seller",
                "unusedC-test-password-hash"
        );

        userRepository.save(sellerC);

        sellerProfileService.createProfile(SELLER_A_ID);
        flushAndClear();

        SellerProfile persistedCreatedSellerAProfile = sellerProfileRepository.findById(SELLER_A_ID).orElseThrow();

        assertEquals(SellerOnboardingStatus.DRAFT, persistedCreatedSellerAProfile.getStatus());
        assertEquals(NOW, persistedCreatedSellerAProfile.getCreatedAt());
        entityManager.clear();

        sellerProfileService.createProfile(SELLER_B_ID);
        flushAndClear();

        SellerProfile persistedCreatedSellerBProfile = sellerProfileRepository.findById(SELLER_B_ID).orElseThrow();

        assertEquals(SellerOnboardingStatus.DRAFT, persistedCreatedSellerBProfile.getStatus());
        assertEquals(NOW, persistedCreatedSellerBProfile.getCreatedAt());
        entityManager.clear();

        sellerProfileService.createProfile(SELLER_C_ID);
        flushAndClear();

        SellerProfile persistedCreatedSellerCProfile = sellerProfileRepository.findById(SELLER_C_ID).orElseThrow();

        assertEquals(SellerOnboardingStatus.DRAFT, persistedCreatedSellerCProfile.getStatus());
        assertEquals(NOW, persistedCreatedSellerCProfile.getCreatedAt());
        entityManager.clear();

        Instant olderSubmission = NOW.plus(Duration.ofHours(1));

        testClock.setInstant(olderSubmission);
        sellerProfileService.submitForReview(SELLER_A_ID);

        Instant newerSubmission = NOW.plus(Duration.ofHours(2));

        testClock.setInstant(newerSubmission);
        sellerProfileService.submitForReview(SELLER_B_ID);

        flushAndClear();

        Page<SellerProfileResponse> result = sellerProfileService.getPendingProfiles(PageRequest.of(0, 20));

        assertEquals(2, result.getTotalElements());
        assertEquals(SELLER_B_ID, result.getContent().getFirst().userId());
        assertEquals(SELLER_A_ID, result.getContent().get(1).userId());

        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, result.getContent().getFirst().status());
        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, result.getContent().get(1).status());

        assertEquals(newerSubmission, result.getContent().getFirst().submittedAt());
        assertEquals(olderSubmission, result.getContent().get(1).submittedAt());

    }

    //    Customer can't invoke admin methods
    @Test
    @WithMockUser(username = "integration-customer", roles = "CUSTOMER")
    void customerCantVerifySeller() {
        createdAndSubmittedProfile();

        assertThrows(AccessDeniedException.class, () -> sellerProfileService.verifyProfile(USER_ID));
        flushAndClear();

        SellerProfile persistedVerifiedSellerProfile = sellerProfileRepository.findById(USER_ID).orElseThrow();
        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, persistedVerifiedSellerProfile.getStatus());
        assertNull(persistedVerifiedSellerProfile.getVerifiedAt());
    }

//    HELPER METHODS

    private void createdAndSubmittedProfile() {
        sellerProfileService.createProfile(SellerOnboardingIntegrationTest.USER_ID);
        flushAndClear();

        SellerProfile persistedCreatedSellerProfile = sellerProfileRepository.findById(SellerOnboardingIntegrationTest.USER_ID).orElseThrow();

        assertEquals(SellerOnboardingStatus.DRAFT, persistedCreatedSellerProfile.getStatus());
        assertEquals(NOW, persistedCreatedSellerProfile.getCreatedAt());
        entityManager.clear();

        sellerProfileService.submitForReview(SellerOnboardingIntegrationTest.USER_ID);
        flushAndClear();

        SellerProfile persistedSubmittedSellerProfile = sellerProfileRepository.findById(SellerOnboardingIntegrationTest.USER_ID).orElseThrow();
        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, persistedSubmittedSellerProfile.getStatus());
        assertEquals(NOW, persistedSubmittedSellerProfile.getSubmittedAt());
        assertEquals(NOW, persistedSubmittedSellerProfile.getUpdatedAt());
        entityManager.clear();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }


//    MUTABLE CLOCK

    public static class MutableClock extends Clock {

        private Instant currentInstant;
        private final ZoneId zone;

        public MutableClock(Instant initialInstant, ZoneId zone) {
            this.currentInstant = initialInstant;
            this.zone = zone;
        }

        public void setInstant(Instant newInstant) {
            this.currentInstant = newInstant;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId newZone) {
            return new MutableClock(currentInstant, newZone);
        }

        @Override
        public Instant instant() {
            return currentInstant;
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class TestClockConfiguration {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW, ZoneOffset.UTC);
        }
    }
}

