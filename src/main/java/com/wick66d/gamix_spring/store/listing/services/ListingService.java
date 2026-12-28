package com.wick66d.gamix_spring.store.listing.services;

import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.identity.UserDirectory;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.seller.SellerEligibility;
import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.*;
import com.wick66d.gamix_spring.store.category.CategoryRepository;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.events.ListingPublishedEvent;
import com.wick66d.gamix_spring.store.events.ListingUnpublishedEvent;
import com.wick66d.gamix_spring.store.listing.ListingTextNormalizer;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeRepository;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeStatus;
import com.wick66d.gamix_spring.store.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store.listing.entities.DraftListingDetails;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.entities.UpdateListingDetails;
import com.wick66d.gamix_spring.store.listing.entities.moderation.LifecycleActorType;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingLifecycleActionType;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingModerationAction;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingModerationActionRepository;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.mapper.StoreEventMapper;
import com.wick66d.gamix_spring.store.mapper.StoreMapper;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.platform.PlatformRepository;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import com.wick66d.gamix_spring.store.region.RegionRepository;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.jspecify.annotations.NonNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;


@Slf4j
@Service
public class ListingService {
    private final ListingRepository listingRepository;
    private final DeliveryCodeRepository deliveryCodeRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final PlatformRepository platformRepository;
    private final RegionRepository regionRepository;
    private final UserDirectory userDirectory;
    private final ListingModerationActionRepository moderationActionRepository;
    private final SellerEligibility sellerEligibility;
    private final ListingTextNormalizer textNormalizer;
    private final StoreEventMapper eventMapper;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final StoreMapper storeMapper;
    private final MinimumPricePolicy minimumPricePolicy;
    private static final String OFFER_FINGERPRINT_CONSTRAINT = "uq_listing_offer_fingerprint_not_deleted";

    public ListingService(ListingRepository listingRepository, DeliveryCodeRepository deliveryCodeRepository, PlatformRepository platformRepository, RegionRepository regionRepository,
                          ProductRepository productRepository, CategoryRepository categoryRepository, UserDirectory userDirectory, ListingModerationActionRepository moderationActionRepository, SellerEligibility sellerEligibility, ListingTextNormalizer textNormalizer, StoreEventMapper eventMapper, ApplicationEventPublisher events, Clock clock, StoreMapper storeMapper, MinimumPricePolicy minimumPricePolicy) {
        this.listingRepository = listingRepository;
        this.deliveryCodeRepository = deliveryCodeRepository;
        this.platformRepository = platformRepository;
        this.regionRepository = regionRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.userDirectory = userDirectory;
        this.moderationActionRepository = moderationActionRepository;
        this.sellerEligibility = sellerEligibility;
        this.textNormalizer = textNormalizer;
        this.eventMapper = eventMapper;
        this.events = events;
        this.clock = clock;
        this.storeMapper = storeMapper;
        this.minimumPricePolicy = minimumPricePolicy;
    }

    //SELLER METHODS

    @Transactional
    public ListingDTO createDraftListing(CreateListingDTO dto, UUID sellerId) {
        Instant now = clock.instant();
        sellerEligibility.requireVerifiedSeller(sellerId);

        User seller = userDirectory.referenceTo(sellerId);

        Product product = getProduct(dto.productId());
        Category category = getCategory(dto.categoryId(), product.getId());
        Platform platform = getPlatform(dto.platformId(), product.getId());
        Region region = getRegion(dto.regionId(), product.getId());

        ListingTextNormalizer.NormalizedText normalizedText = textNormalizer.normalizeTitle(dto.title());

        boolean duplicateExists = listingRepository.existsBySeller_IdAndProduct_IdAndCategory_IdAndPlatform_IdAndRegion_IdAndTitleKeyAndStatusNot(
                sellerId,
                product.getId(),
                category.getId(),
                platform.getId(),
                region.getId(),
                normalizedText.comparisonKey(),
                ListingStatus.DELETED
        );

        if (duplicateExists)
            throw new DuplicateListingException("You already have this offer for the selected product, platform and region");


        DraftListingDetails details = new DraftListingDetails(
                normalizedText.displayValue(),
                normalizedText.comparisonKey(),
                dto.description(),
                dto.price(),
                Currency.EUR,
                dto.quantityInStock(),
                dto.listingType()
        );


        Listing listing = Listing.createDraft(
                details,
                minimumPricePolicy,
                seller,
                product,
                category,
                platform,
                region,
                now);
        Listing savedListing;
        try {
            savedListing = listingRepository.saveAndFlush(listing);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException cve && OFFER_FINGERPRINT_CONSTRAINT.equals(cve.getConstraintName())) {
                throw new DuplicateListingException("You already have this offer for the selected product, platform and region", ex);
            }
            throw ex;
        }

        recordAction(savedListing, ListingLifecycleActionType.CREATED, null, savedListing.getStatus(), LifecycleActorType.SELLER, sellerId, null, now);

        return storeMapper.toDto(savedListing);
    }

    @Transactional(readOnly = true)
    public Page<ListingDTO> getOwnListings(UUID sellerId, Pageable pageable) {
        return listingRepository.findAllBySeller_IdAndStatusNotOrderByCreatedAtDesc(sellerId, ListingStatus.DELETED, pageable)
                .map(storeMapper::toDto);
    }

    @Transactional(readOnly = true)
    public ListingDTO getOwnListing(UUID sellerId, Long listingId) {
        Listing listing = listingRepository.findByIdAndSeller_IdAndStatusNot(listingId, sellerId,
                ListingStatus.DELETED).orElseThrow(() -> new ListingNotFoundException("Specified listing was not found."));

        return storeMapper.toDto(listing);
    }

    @Transactional
    public ListingDTO updateOwnListing(UUID sellerId, Long listingId, UpdateListingDTO dto) {
        sellerEligibility.requireVerifiedSeller(sellerId);

        Listing listing = getOwnedLockedListing(listingId, sellerId);

        listing.requireEditable();

        Instant now = clock.instant();

        ListingTextNormalizer.NormalizedText normalizedTitle = dto.title() == null ?
                null : textNormalizer.normalizeTitle(dto.title());

        String effectiveTitleKey = normalizedTitle == null ?
                listing.getTitleKey() : normalizedTitle.comparisonKey();


        Platform effectivePlatform = listing.getPlatform();
        if (dto.platformId() != null
                && !dto.platformId().equals(listing.getPlatform().getId())) {
            effectivePlatform = getPlatform(
                    dto.platformId(),
                    listing.getProduct().getId()
            );
        }

        Region effectiveRegion = listing.getRegion();
        if (dto.regionId() != null
                && !dto.regionId().equals(listing.getRegion().getId())) {
            effectiveRegion = getRegion(
                    dto.regionId(),
                    listing.getProduct().getId()
            );
        }

        boolean titleKeyChanged =
                normalizedTitle != null
                        && !normalizedTitle.comparisonKey().equals(listing.getTitleKey());

        boolean platformChanged =
                !Objects.equals(
                        effectivePlatform.getId(),
                        listing.getPlatform().getId()
                );

        boolean regionChanged =
                !Objects.equals(
                        effectiveRegion.getId(),
                        listing.getRegion().getId()
                );

        boolean fingerprintChanged = titleKeyChanged || platformChanged || regionChanged;

        if (fingerprintChanged) {
            boolean duplicateExists = listingRepository.existsBySeller_IdAndProduct_IdAndCategory_IdAndPlatform_IdAndRegion_IdAndTitleKeyAndIdNotAndStatusNot(
                    sellerId,
                    listing.getProduct().getId(),
                    listing.getCategory().getId(),
                    effectivePlatform.getId(),
                    effectiveRegion.getId(),
                    effectiveTitleKey,
                    listing.getId(),       // exclude this listing
                    ListingStatus.DELETED // ignore deleted listings
            );

            if (duplicateExists) {
                throw new DuplicateListingException("A listing with the same offer details exists");
            }
        }


        UpdateListingDetails details = new UpdateListingDetails(
                normalizedTitle == null ? null : normalizedTitle.displayValue(),
                normalizedTitle == null ? null : normalizedTitle.comparisonKey(),
                dto.description(),
                dto.price(),
                dto.quantityInStock(),
                platformChanged ? effectivePlatform : null,
                regionChanged ? effectiveRegion : null
        );

        ListingStatus statusBefore = listing.getStatus();

        boolean changed = listing.updateDetails(details, minimumPricePolicy, now);

        if (changed) {
            try {
                listingRepository.flush();
            } catch (DataIntegrityViolationException ex) {
                if (ex.getCause() instanceof ConstraintViolationException cve && OFFER_FINGERPRINT_CONSTRAINT.equals(cve.getConstraintName())) {
                    throw new DuplicateListingException("You already have this offer for the selected product, platform and region", ex);
                }
                throw ex;
            }
            publishProjectionChange(statusBefore, listing);
            recordUpdateLifecycleAction(
                    listing,
                    statusBefore,
                    listing.getStatus(),
                    sellerId,
                    now
            );
        }
        return this.storeMapper.toDto(listing);
    }

    @Transactional
    public void deleteOwnListing(UUID sellerId, String reason, Long listingId) {
        sellerEligibility.requireVerifiedSeller(sellerId);

        Listing listing = getOwnedLockedListing(listingId, sellerId);

        ListingStatus before = listing.getStatus();

        boolean wasPublic = listing.getStatus() == ListingStatus.ACTIVE;
        Instant now = clock.instant();

        if (!listing.getActiveReservations().isEmpty()) {
            throw new InvalidListingTransitionException("A listing with pending reservations for order cannot be deleted. " +
                    "Start by pausing a listing to reject new orders.");
        }

        listing.markDeleted(DeleteSource.SELLER, sellerId, reason, now);

        if (listing.getListingType() == ListingType.AUTODELIVERY) {
            deliveryCodeRepository.removeAvailableByListingId(
                    listing.getId(), DeliveryCodeStatus.AVAILABLE, DeliveryCodeStatus.REMOVED, now);
        }

        if (wasPublic) {
            events.publishEvent(new ListingUnpublishedEvent(listing.getId(), UnpublishReason.DELETED));
        }

        recordAction(listing, ListingLifecycleActionType.DELETED, before, listing.getStatus(), LifecycleActorType.SELLER, sellerId, reason, now);
    }

    @Transactional
    public void submitOwnReview(UUID sellerId, Long listingId) {
        sellerEligibility.requireVerifiedSeller(sellerId);

        Listing listing = getOwnedLockedListing(listingId, sellerId);

        ListingStatus before = listing.getStatus();
        Instant now = clock.instant();

        listing.submitForReview(now, now);

        recordAction(listing, ListingLifecycleActionType.SUBMITTED_FOR_REVIEW, before, listing.getStatus(), LifecycleActorType.SELLER, sellerId, null, now);
    }

    @Transactional
    public void pauseOwnListing(UUID sellerId, Long listingId, String pauseReason) {
        sellerEligibility.requireVerifiedSeller(sellerId);

        Listing listing = getOwnedLockedListing(listingId, sellerId);
        ListingStatus before = listing.getStatus();
        Instant now = clock.instant();

        listing.pause(PauseSource.SELLER, sellerId, pauseReason, now);

        events.publishEvent(new ListingUnpublishedEvent(listing.getId(), UnpublishReason.PAUSED));

        recordAction(listing, ListingLifecycleActionType.PAUSED, before, listing.getStatus(), LifecycleActorType.SELLER, sellerId, pauseReason, now);
    }

    @Transactional
    public void resumeOwnListing(UUID sellerId, Long listingId) {
        sellerEligibility.requireVerifiedSeller(sellerId);

        Listing listing = getOwnedLockedListing(listingId, sellerId);
        ListingStatus before = listing.getStatus();
        Instant now = clock.instant();

        listing.resumeBySeller(sellerId, now);

        ListingPublishedEvent event = eventMapper.toListingPublishedEvent(listing);

        events.publishEvent(event);

        recordAction(listing, ListingLifecycleActionType.RESUMED, before, listing.getStatus(), LifecycleActorType.SELLER, sellerId, null, now);
    }


    //ADMIN METHODS

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public Page<ListingDTO> getPendingListings(Pageable pageable) {
        return listingRepository.findAllByStatusOrderBySubmittedAtDesc(ListingStatus.PENDING_REVIEW, pageable)
                .map(storeMapper::toDto);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public ListingDTO getPendingListing(Long listingId) {
        Listing listing = this.listingRepository.findById(listingId)
                .filter(l -> l.getStatus() == ListingStatus.PENDING_REVIEW)
                .orElseThrow(() -> new ListingNotFoundException("Specified listing not found"));
        return storeMapper.toDto(listing);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void resumeListing(Long listingId, UUID adminId) {
        Listing listing = getListingForModeration(listingId);
        sellerEligibility.requireVerifiedSeller(listing.getSeller().getId()); //checks and doesn't allow if seller is suspended even for admin to resume

        Instant now = clock.instant();
        ListingStatus before = listing.getStatus();

        listing.resumeByAdmin(adminId, now);

        ListingPublishedEvent event = eventMapper.toListingPublishedEvent(listing);
        events.publishEvent(event);

        recordAction(listing, ListingLifecycleActionType.RESUMED, before, listing.getStatus(), LifecycleActorType.ADMIN, adminId, null, now);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void pauseListing(UUID adminId, Long listingId, String pauseReason) {
        Listing listing = getListingForModeration(listingId);
        ListingStatus before = listing.getStatus();
        Instant now = clock.instant();

        listing.pause(PauseSource.ADMIN, adminId, pauseReason, now);

        events.publishEvent(new ListingUnpublishedEvent(listing.getId(), UnpublishReason.PAUSED));
        recordAction(listing, ListingLifecycleActionType.PAUSED, before, listing.getStatus(), LifecycleActorType.ADMIN, adminId, pauseReason, now);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void approveListing(Long listingId, UUID adminId) {
        Listing listing = getListingForModeration(listingId);
        sellerEligibility.requireVerifiedSeller(listing.getSeller().getId()); //checks and doesn't allow if seller is suspended even for admin to resume

        Instant now = clock.instant();
        ListingStatus before = listing.getStatus();

        listing.approve(adminId, now, now);

        ListingPublishedEvent event = eventMapper.toListingPublishedEvent(listing);
        events.publishEvent(event);

        recordAction(listing, ListingLifecycleActionType.APPROVED, before, listing.getStatus(), LifecycleActorType.ADMIN, adminId, null, now);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void rejectListing(UUID adminId, Long listingId, String rejectionReason) {
        Listing listing = getListingForModeration(listingId);
        Instant now = clock.instant();

        ListingStatus before = listing.getStatus();

        listing.reject(adminId, now, rejectionReason, now);

        recordAction(listing, ListingLifecycleActionType.REJECTED, before, listing.getStatus(), LifecycleActorType.ADMIN, adminId, rejectionReason, now);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void softDeleteListing(UUID adminId, String reason, Long listingId) {
        Listing listing = getListingForModeration(listingId);
        if (!listing.getActiveReservations().isEmpty()) {
            throw new InvalidListingTransitionException("A listing with pending reservations cannot be deleted. Pause it first.");
        }

        Instant now = clock.instant();
        boolean wasPublic = listing.getStatus() == ListingStatus.ACTIVE;

        ListingStatus before = listing.getStatus();

        listing.markDeleted(DeleteSource.ADMIN, adminId, reason, now);
        if (listing.getListingType() == ListingType.AUTODELIVERY) {
            deliveryCodeRepository.removeAvailableByListingId(
                    listing.getId(), DeliveryCodeStatus.AVAILABLE, DeliveryCodeStatus.REMOVED, now);
        }
        if (wasPublic) {
            events.publishEvent(new ListingUnpublishedEvent(listing.getId(), UnpublishReason.DELETED));
        }

        recordAction(listing, ListingLifecycleActionType.DELETED, before, listing.getStatus(), LifecycleActorType.ADMIN, adminId, reason, now);
    }

    private void publishProjectionChange(ListingStatus before, Listing listing) {
        boolean wasProjected = before == ListingStatus.ACTIVE;
        boolean isProjected = listing.getStatus() == ListingStatus.ACTIVE;

        if (wasProjected && !isProjected) {
            events.publishEvent(new ListingUnpublishedEvent(listing.getId(), UnpublishReason.REQUIRES_REVIEW));
        } else if (!wasProjected && isProjected) {
            events.publishEvent(eventMapper.toListingPublishedEvent(listing));
        } else if (isProjected) {
            events.publishEvent(eventMapper.toListingUpdatedEvent(listing));
        }
    }

    private void recordAction(
            Listing listing,
            ListingLifecycleActionType actionType,
            ListingStatus fromStatus,
            ListingStatus toStatus,
            LifecycleActorType actorType,
            UUID actorId,
            String reason,
            Instant occurredAt
    ) {
        moderationActionRepository.save(
                ListingModerationAction.record(
                        listing,
                        actionType,
                        fromStatus,
                        toStatus,
                        actorType,
                        actorId,
                        reason,
                        occurredAt
                )
        );
    }

    private void recordUpdateLifecycleAction(
            Listing listing,
            ListingStatus before,
            ListingStatus after,
            UUID sellerId,
            Instant occurredAt
    ) {
        if (before == ListingStatus.ACTIVE
                && after == ListingStatus.PENDING_REVIEW) {

            recordAction(
                    listing,
                    ListingLifecycleActionType.EDITED_REQUIRES_REVIEW,
                    before,
                    listing.getStatus(),
                    LifecycleActorType.SELLER,
                    sellerId,
                    "Moderation-sensitive fields changed",
                    occurredAt
            );

        } else if (before == ListingStatus.REJECTED
                && after == ListingStatus.DRAFT) {

            recordAction(
                    listing,
                    ListingLifecycleActionType.EDITED_AFTER_REJECTION,
                    before,
                    listing.getStatus(),
                    LifecycleActorType.SELLER,
                    sellerId,
                    "Rejected listing was edited",
                    occurredAt
            );
        } else if (before == ListingStatus.PAUSED &&
                listing.getLastPauseSource() == PauseSource.SELLER &&
                after == ListingStatus.PENDING_REVIEW) {
            recordAction(
                    listing,
                    ListingLifecycleActionType.EDITED_AFTER_PAUSE,
                    before,
                    listing.getStatus(),
                    LifecycleActorType.SELLER,
                    sellerId,
                    "Paused by seller listing was edited",
                    occurredAt
            );
        }
    }

    private @NonNull Product getProduct(Long id) {
        return this.productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("The product for this listing is not found."));
    }

    private @NonNull Category getCategory(Long id, Long productId) {
        return this.categoryRepository.findByIdAndProduct_Id(id, productId)
                .orElseThrow(() -> new CategoryMismatchException("This category is not valid for the paired product."));
    }

    private @NonNull Platform getPlatform(Long id, Long productId) {
        return this.platformRepository.findByIdAndProduct_Id(id, productId)
                .orElseThrow(() -> new PlatformNotSupportedException("This platform is not supported for this product."));
    }

    private @NonNull Region getRegion(Long id, Long productId) {
        return this.regionRepository.findByIdAndProduct_Id(id, productId)
                .orElseThrow(() -> new RegionNotSupportedException("This region is not supported for this product."));
    }

    private @NonNull Listing getOwnedLockedListing(Long listingId, UUID sellerId) {
        return this.listingRepository.findByIdAndSellerIdForUpdate(listingId, sellerId)
                .orElseThrow(() -> new ListingNotFoundException("Specified listing was not found."));
    }

    private @NonNull Listing getListingForModeration(Long listingId) {
        return this.listingRepository.findByIdForUpdate(listingId)
                .orElseThrow(() -> new ListingNotFoundException("Specified listing was not found."));
    }


}
