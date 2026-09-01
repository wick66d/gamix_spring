package com.wick66d.gamix_spring.seller;

import com.wick66d.gamix_spring.events.SellerRejectedEvent;
import com.wick66d.gamix_spring.events.SellerSuspendedEvent;
import com.wick66d.gamix_spring.events.SellerVerifiedEvent;
import com.wick66d.gamix_spring.exception.DuplicateSellerException;
import com.wick66d.gamix_spring.exception.SellerNotFoundException;
import com.wick66d.gamix_spring.exception.SellerNotVerifiedException;
import com.wick66d.gamix_spring.exception.UserNotFoundException;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SellerProfileServiceTest {

    private static final UUID USER_ID =
            UUID.fromString("20000000-0000-0000-0000-000000000002");

    private static final Instant CREATED_AT =
            Instant.parse("2026-08-29T08:00:00Z");

    private static final Instant NOW =
            Instant.parse("2026-08-29T09:00:00Z");

    @Mock
    private SellerProfileRepository sellerProfileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private SellerProfileService sellerProfileService;

    @BeforeEach
    void setUp(){
        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);

        sellerProfileService = new SellerProfileService(
                eventPublisher,
                userRepository,
                sellerProfileRepository,
                fixedClock
        );
    }

    @Test
    void createProfileCreatesAndSavesDraftProfile(){
        User user = activeUser();

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(sellerProfileRepository.existsById(USER_ID)).thenReturn(false);

        SellerProfileResponse response = sellerProfileService.createProfile(USER_ID);

        ArgumentCaptor<SellerProfile> profileCaptor =
                ArgumentCaptor.forClass(SellerProfile.class);

        verify(sellerProfileRepository).save(profileCaptor.capture());

        SellerProfile savedProfile = profileCaptor.getValue();

        assertSame(user, savedProfile.getUser());
        assertEquals(SellerOnboardingStatus.DRAFT, savedProfile.getStatus());
        assertEquals(NOW, savedProfile.getCreatedAt());

        assertEquals("testUser", response.username());
        assertEquals(SellerOnboardingStatus.DRAFT, response.status());
        assertEquals(NOW, response.createdAt());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createProfileRejectsUnknownUser(){
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> sellerProfileService.createProfile(USER_ID));

        verifyNoInteractions(sellerProfileRepository, eventPublisher);
    }

    @Test
    void createProfileRejectsDuplicateProfile(){
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser()));
        when(sellerProfileRepository.existsById(USER_ID)).thenReturn(true);

        assertThrows(DuplicateSellerException.class, () -> sellerProfileService.createProfile(USER_ID));

        verify(sellerProfileRepository, never()).save(any(SellerProfile.class));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void getMyProfileReturnsMappedProfile(){
        SellerProfile profile = profileWithStatus(SellerOnboardingStatus.DRAFT);
        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));

        SellerProfileResponse response = sellerProfileService.getMyProfile(USER_ID);

        assertEquals(USER_ID, response.userId());
        assertEquals("testUser", response.username());
        assertEquals(SellerOnboardingStatus.DRAFT, response.status());
        assertEquals(CREATED_AT, response.createdAt());
    }

    @Test
    void getMyProfileRejectsMissingProfile(){
        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(SellerNotFoundException.class, () -> sellerProfileService.getMyProfile(USER_ID));
    }

    @Test
    void submitForReviewDelegatesTransistionUsingFixedClock(){
        SellerProfile profile = new SellerProfile(activeUser(), CREATED_AT);

        assertEquals(SellerOnboardingStatus.DRAFT, profile.getStatus());

        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));

        SellerProfileResponse response = sellerProfileService.submitForReview(USER_ID);
        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, profile.getStatus());

        assertEquals(NOW, profile.getSubmittedAt());
        assertEquals(NOW, profile.getUpdatedAt());

        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, response.status());
        assertEquals(NOW, response.submittedAt());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    @WithMockUser(username = "integration-admin", roles = "ADMIN")
    void verifyProfilePublishesSellerVerifiedEvent(){
        SellerProfile profile = profileWithStatus(SellerOnboardingStatus.VERIFIED);
        when(profile.getVerifiedAt()).thenReturn(NOW);
        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));

        SellerProfileResponse response = sellerProfileService.verifyProfile(USER_ID);

        verify(profile).verify(NOW);

        ArgumentCaptor<SellerVerifiedEvent> eventCaptor =
                ArgumentCaptor.forClass(SellerVerifiedEvent.class);

        verify(eventPublisher).publishEvent(eventCaptor.capture());

        assertEquals(SellerOnboardingStatus.VERIFIED, response.status());
        assertEquals(new SellerVerifiedEvent(USER_ID, NOW), eventCaptor.getValue());
    }

    @Test
    @WithMockUser(username = "integration-admin", roles = "ADMIN")
    void rejectProfilePublishesSellerRejectedEvent(){
        String reason = "Missing required information";
        SellerProfile profile = profileWithStatus(SellerOnboardingStatus.REJECTED);

        when(profile.getRejectedAt()).thenReturn(NOW);
        when(profile.getRejectionReason()).thenReturn(reason);
        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));

        SellerProfileResponse response = sellerProfileService.rejectProfile(USER_ID, reason);

        verify(profile).reject(reason, NOW);

        ArgumentCaptor<SellerRejectedEvent> eventCaptor =
                ArgumentCaptor.forClass(SellerRejectedEvent.class);

        verify(eventPublisher).publishEvent(eventCaptor.capture());

        assertEquals(SellerOnboardingStatus.REJECTED, response.status());
        assertEquals(new SellerRejectedEvent(USER_ID, NOW, reason), eventCaptor.getValue());
    }

    @Test
    @WithMockUser(username = "integration-admin", roles = "ADMIN")
    void suspendProfilePublishesSellerSuspendedEvent(){
        String reason = "Fraudulent activity";
        SellerProfile profile = profileWithStatus(SellerOnboardingStatus.SUSPENDED);

        when(profile.getSuspendedAt()).thenReturn(NOW);
        when(profile.getSuspensionReason()).thenReturn(reason);
        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));

        SellerProfileResponse response = sellerProfileService.suspendProfile(USER_ID, reason);

        verify(profile).suspend(reason, NOW);

        ArgumentCaptor<SellerSuspendedEvent> eventCaptor =
                ArgumentCaptor.forClass(SellerSuspendedEvent.class);

        verify(eventPublisher).publishEvent(eventCaptor.capture());

        assertEquals(SellerOnboardingStatus.SUSPENDED, response.status());
        assertEquals(new SellerSuspendedEvent(USER_ID, reason, NOW), eventCaptor.getValue());
    }

    @Test
    void failedTransitionDoesNotPublishEvent(){
        SellerProfile profile = mock(SellerProfile.class);
        doThrow(new IllegalStateException("Invalid transition"))
                .when(profile).verify(NOW);

        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));

        assertThrows(IllegalStateException.class, () -> sellerProfileService.verifyProfile(USER_ID));

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void missingProfileDoesNotPublishEvent(){

        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(SellerNotFoundException.class, () -> sellerProfileService.suspendProfile(USER_ID, "FRAUDULENT ACTIVITY"));

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void requireVerifiedSellerAllowsVerifiedProfile(){
        SellerProfile sellerProfile = mock(SellerProfile.class);
        when(sellerProfile.canSell()).thenReturn(true);
        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.of(sellerProfile));

        sellerProfileService.requireVerifiedSeller(USER_ID);

        verify(sellerProfile).canSell();
    }

    @Test
    void requireVerifiedSellerRejectsUnverifiedProfile(){
        SellerProfile sellerProfile = mock(SellerProfile.class);
        when(sellerProfile.canSell()).thenReturn(false);
        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.of(sellerProfile));

        assertThrows(SellerNotVerifiedException.class, () ->
                sellerProfileService.requireVerifiedSeller(USER_ID));

    }

    @Test
    void requireVerifiedSellerRejectsMissingProfile(){
        when(sellerProfileRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(SellerNotFoundException.class, () ->
                sellerProfileService.requireVerifiedSeller(USER_ID));
    }

    @Test
    void getPendingProfilesMapsPageAndPreservesPagination(){
        SellerProfile pendingProfile = profileWithStatus(SellerOnboardingStatus.PENDING_REVIEW);
        Pageable pageable = PageRequest.of(0, 20);

        Page<SellerProfile> profiles = new PageImpl<>(List.of(pendingProfile), pageable, 1);

        when(sellerProfileRepository.findByStatusOrderBySubmittedAtDesc(
                SellerOnboardingStatus.PENDING_REVIEW, pageable)).thenReturn(profiles);

        Page<SellerProfileResponse> result = sellerProfileService.getPendingProfiles(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(20, result.getSize());
        assertEquals(USER_ID, result.getContent().getFirst().userId());
        assertEquals(SellerOnboardingStatus.PENDING_REVIEW, result.getContent().getFirst().status());

    }



    private SellerProfile profileWithStatus(SellerOnboardingStatus status) {
        SellerProfile profile = mock(SellerProfile.class);

        when(profile.getId()).thenReturn(USER_ID);
        when(profile.getUser()).thenReturn(activeUser());
        when(profile.getStatus()).thenReturn(status);
        when(profile.getCreatedAt()).thenReturn(CREATED_AT);

        return profile;
    }

    private User activeUser() {
        return new User(USER_ID, "test@user.com", "testUser", "pswhash");
    }
}
