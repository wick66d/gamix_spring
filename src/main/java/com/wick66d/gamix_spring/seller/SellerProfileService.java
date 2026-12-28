package com.wick66d.gamix_spring.seller;

import com.wick66d.gamix_spring.exception.DuplicateSellerException;
import com.wick66d.gamix_spring.exception.SellerNotFoundException;
import com.wick66d.gamix_spring.exception.SellerNotVerifiedException;
import com.wick66d.gamix_spring.exception.UserNotFoundException;
import com.wick66d.gamix_spring.identity.UserDirectory;
import com.wick66d.gamix_spring.identity.entities.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class SellerProfileService implements SellerEligibility {
    private final UserDirectory userDirectory;
    private final SellerProfileRepository sellerProfileRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    SellerProfileService(ApplicationEventPublisher eventPublisher, UserDirectory userDirectory, SellerProfileRepository sellerProfileRepository, Clock clock) {
        this.eventPublisher = eventPublisher;
        this.userDirectory = userDirectory;
        this.sellerProfileRepository = sellerProfileRepository;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public void requireVerifiedSeller(UUID sellerId) {
        SellerProfile sellerProfile = sellerProfileRepository.findById(sellerId).orElseThrow(() ->
                new SellerNotFoundException("Seller profile doesn't exist"));

        if (!sellerProfile.canSell()) {
            throw new SellerNotVerifiedException("Only verified sellers can perform this operation");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canSell(UUID sellerId) {
        return sellerProfileRepository.findById(sellerId)
                .map(SellerProfile::canSell).orElse(false);
    }


    @Transactional
    public SellerProfileResponse createProfile(UUID userId) {
        Instant now = clock.instant();
        User user = userDirectory.findById(userId).orElseThrow(() -> new UserNotFoundException("User not found"));
        if (!sellerProfileRepository.existsById(userId)) {
            SellerProfile sellerProfile = new SellerProfile(user, now);
            try {
                sellerProfileRepository.saveAndFlush(sellerProfile);
            } catch (DataIntegrityViolationException ex) {
                throw new DuplicateSellerException("A seller of this user already exists");
            }
            return SellerProfileResponse.from(sellerProfile);
        } else throw new DuplicateSellerException("A seller of this user already exists");
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse getMyProfile(UUID userId) {
        SellerProfile sellerProfile = sellerProfileRepository.findById(userId).orElseThrow(() ->
                new SellerNotFoundException("Seller doesn't exist"));

        return SellerProfileResponse.from(sellerProfile);
    }


    @Transactional
    public SellerProfileResponse submitForReview(UUID userId) {
        Instant now = clock.instant();

        SellerProfile sellerProfile = sellerProfileRepository.findById(userId).orElseThrow(() ->
                new SellerNotFoundException("Seller doesn't exist"));

        sellerProfile.submitForReview(now);

        return SellerProfileResponse.from(sellerProfile);
    }

    //    Admin only call
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public Page<SellerProfileResponse> getPendingProfiles(Pageable pageable) {
        return sellerProfileRepository
                .findByStatusOrderBySubmittedAtDesc(SellerOnboardingStatus.PENDING_REVIEW, pageable)
                .map(SellerProfileResponse::from);
    }

    //    Admin only call
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public SellerProfileResponse verifyProfile(UUID userId) {
        Instant now = clock.instant();
        SellerProfile sellerProfile = sellerProfileRepository.findById(userId).orElseThrow(() ->
                new SellerNotFoundException("Seller doesn't exist"));

        sellerProfile.verify(now);

        eventPublisher.publishEvent(new SellerVerifiedEvent(sellerProfile.getId(), sellerProfile.getVerifiedAt()));

        return SellerProfileResponse.from(sellerProfile);
    }

    //    Admin only call
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public SellerProfileResponse rejectProfile(UUID userId, String reason) {
        Instant now = clock.instant();

        SellerProfile sellerProfile = sellerProfileRepository.findById(userId).orElseThrow(() ->
                new SellerNotFoundException("Seller doesn't exist"));

        sellerProfile.reject(reason, now);

        eventPublisher.publishEvent(new SellerRejectedEvent(sellerProfile.getId(), sellerProfile.getRejectedAt(), sellerProfile.getRejectionReason()));

        return SellerProfileResponse.from(sellerProfile);
    }

    //    Admin only call
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public SellerProfileResponse suspendProfile(UUID userId, String suspensionReason) {
        Instant now = clock.instant();

        SellerProfile sellerProfile = sellerProfileRepository.findById(userId).orElseThrow(() ->
                new SellerNotFoundException("Seller doesn't exist"));

        sellerProfile.suspend(suspensionReason, now);

        eventPublisher.publishEvent(new SellerSuspendedEvent(sellerProfile.getId(), sellerProfile.getSuspensionReason(), sellerProfile.getSuspendedAt()));

        return SellerProfileResponse.from(sellerProfile);
    }

}
