package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.identity.UserDirectory;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.seller.SellerEligibility;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.MinimumPricePolicyImpl;
import com.wick66d.gamix_spring.store.PauseSource;
import com.wick66d.gamix_spring.store.UnpublishReason;
import com.wick66d.gamix_spring.store.category.CategoryRepository;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.events.ListingPublishedEvent;
import com.wick66d.gamix_spring.store.events.ListingUnpublishedEvent;
import com.wick66d.gamix_spring.store.events.ListingUpdatedEvent;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeRepository;
import com.wick66d.gamix_spring.store.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.entities.moderation.LifecycleActorType;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingLifecycleActionType;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingModerationAction;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingModerationActionRepository;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.listing.services.ListingService;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Slf4j
@ExtendWith(MockitoExtension.class)
class ListingServiceTest {
    private static final Instant NOW =
            Instant.parse("2026-08-30T12:00:00Z");
    private static final Instant PAUSED_AT = NOW.minusSeconds(1800);
    @Mock
    private ListingRepository listingRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private PlatformRepository platformRepository;
    @Mock
    private RegionRepository regionRepository;
    @Mock
    private DeliveryCodeRepository deliveryCodeRepository;
    @Mock
    private UserDirectory userDirectory;
    @Mock
    private ListingModerationActionRepository moderationActionRepository;
    @Mock
    private SellerEligibility sellerEligibility;
    private final static MinimumPricePolicyImpl minimumPricePolicy = ListingFixtures.minimumPricePolicy;
    @Mock
    private StoreEventMapper eventMapper;
    @Mock
    private StoreMapper storeMapper;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ListingService listingService;

    private static final String FINGERPRINT_CONSTRAINT =
            "uq_listing_offer_fingerprint_not_deleted";
    private static final Long LISTING_ID = ListingFixtures.LISTING_ID;
    private static final UUID ADMIN_ID = ListingFixtures.ADMIN_ID;
    private static final UUID SELLER_ID = ListingFixtures.SELLER_ID;

    @BeforeEach
    void setUp() {
        listingService = new ListingService(
                listingRepository,
                deliveryCodeRepository,
                platformRepository,
                regionRepository,
                productRepository,
                categoryRepository,
                userDirectory,
                moderationActionRepository,
                sellerEligibility,
                new ListingTextNormalizer(),
                eventMapper,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC),
                storeMapper, minimumPricePolicy
        );
    }

    @Nested
    class AdminModeration {
        @Test
        void approveListingPublishesEventAndRecordsApproval() {
            Listing listing = moderated(ListingFixtures.pendingReviewListing());
            ListingPublishedEvent publishedEvent = mock(ListingPublishedEvent.class);

            when(eventMapper.toListingPublishedEvent(listing)).thenReturn(publishedEvent);

            listingService.approveListing(LISTING_ID, ADMIN_ID);

            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            assertEquals(ADMIN_ID, listing.getLastApprovedBy());
            verify(eventPublisher).publishEvent(publishedEvent);

            assertAction(savedAction(), ListingLifecycleActionType.APPROVED,
                    ListingStatus.PENDING_REVIEW, ListingStatus.ACTIVE,
                    LifecycleActorType.ADMIN, ADMIN_ID);
        }

        @Test
        void rejectListingRecordsRejectionAndPublishesNothing() {
            Listing listing = moderated(ListingFixtures.pendingReviewListing());

            listingService.rejectListing(ADMIN_ID, LISTING_ID, "Test reason");

            assertEquals(ListingStatus.REJECTED, listing.getStatus());
            assertEquals("Test reason", listing.getLastRejectionReason());
            assertEquals(ADMIN_ID, listing.getLastRejectedBy());
            verifyNoInteractions(eventPublisher);

            ListingModerationAction action = savedAction();
            assertAction(action, ListingLifecycleActionType.REJECTED,
                    ListingStatus.PENDING_REVIEW, ListingStatus.REJECTED,
                    LifecycleActorType.ADMIN, ADMIN_ID);
            assertEquals("Test reason", action.getReason());
        }

        @Test
        void pauseListingUnpublishesAndRecordsAdminPause() {
            Listing listing = moderated(ListingFixtures.activeListing());

            listingService.pauseListing(ADMIN_ID, LISTING_ID, "Test pause");

            assertEquals(ListingStatus.PAUSED, listing.getStatus());
            assertEquals(PauseSource.ADMIN, listing.getLastPauseSource());
            assertEquals(ADMIN_ID, listing.getLastPausedBy());
            verify(eventPublisher).publishEvent(
                    new ListingUnpublishedEvent(LISTING_ID, UnpublishReason.PAUSED)
            );
            assertAction(savedAction(), ListingLifecycleActionType.PAUSED,
                    ListingStatus.ACTIVE, ListingStatus.PAUSED, LifecycleActorType.ADMIN,
                    ADMIN_ID);
        }

        @Test
        void resumeListingRepublishesAndRecordsResume() {
            Listing listing = moderated(pausedBy(PauseSource.ADMIN, ADMIN_ID));
            ListingPublishedEvent publishedEvent = mock(ListingPublishedEvent.class);

            when(eventMapper.toListingPublishedEvent(listing)).thenReturn(publishedEvent);

            listingService.resumeListing(LISTING_ID, ADMIN_ID);

            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            verify(eventPublisher).publishEvent(publishedEvent);
            assertAction(savedAction(), ListingLifecycleActionType.RESUMED, ListingStatus.PAUSED, ListingStatus.ACTIVE,
                    LifecycleActorType.ADMIN, ADMIN_ID);
        }

        @Test
        void softDeleteOfActiveListingUnpublishesIt() {
            Listing listing = moderated(ListingFixtures.activeListing());

            listingService.softDeleteListing(ADMIN_ID, "Violates policy", LISTING_ID);

            assertEquals(ListingStatus.DELETED, listing.getStatus());
            verify(eventPublisher).publishEvent(new ListingUnpublishedEvent(LISTING_ID, UnpublishReason.DELETED));
            assertAction(savedAction(), ListingLifecycleActionType.DELETED, ListingStatus.ACTIVE, ListingStatus.DELETED,
                    LifecycleActorType.ADMIN, ADMIN_ID);
        }

        @Test
        void softDeleteOfListingUnderReviewPublishesNothing() {
            Listing listing = moderated(ListingFixtures.pendingReviewListing());

            listingService.softDeleteListing(ADMIN_ID, "Violates policy", LISTING_ID);

            assertEquals(ListingStatus.DELETED, listing.getStatus());
            verifyNoInteractions(eventPublisher);
            assertAction(savedAction(), ListingLifecycleActionType.DELETED, ListingStatus.PENDING_REVIEW, ListingStatus.DELETED,
                    LifecycleActorType.ADMIN, ADMIN_ID);
        }

        @Test
        void failedTransitionPublishesAndRecordsNothing() {
            moderated(ListingFixtures.draftListing());

            assertThrows(InvalidListingTransitionException.class, () ->
                    listingService.approveListing(LISTING_ID, ADMIN_ID));

            verifyNoInteractions(eventPublisher, eventMapper, moderationActionRepository);
        }

        @Test
        void unknownListingIsNotFound() {
            assertThrows(ListingNotFoundException.class, () -> listingService.approveListing(LISTING_ID, ADMIN_ID));

            verifyNoInteractions(eventPublisher, moderationActionRepository);
        }
    }

    @Nested
    class SellerLifecycle {
        @Test
        void submitOwnReviewMovesToPendingAndRecordsSubmission() {
            Listing listing = owned(ListingFixtures.draftListing());

            listingService.submitOwnReview(SELLER_ID, LISTING_ID);

            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
            assertEquals(NOW, listing.getSubmittedAt());
            verifyNoInteractions(eventPublisher);
            assertAction(savedAction(), ListingLifecycleActionType.SUBMITTED_FOR_REVIEW,
                    ListingStatus.DRAFT, ListingStatus.PENDING_REVIEW,
                    LifecycleActorType.SELLER, SELLER_ID);
        }

        @Test
        void pauseOwnListingUnpublishesAndRecordsPause() {
            Listing listing = owned(ListingFixtures.activeListing());

            listingService.pauseOwnListing(SELLER_ID, LISTING_ID, "Test pause");

            assertEquals(ListingStatus.PAUSED, listing.getStatus());
            assertEquals(PauseSource.SELLER, listing.getLastPauseSource());
            assertEquals(SELLER_ID, listing.getLastPausedBy());
            verify(eventPublisher).publishEvent(
                    new ListingUnpublishedEvent(LISTING_ID, UnpublishReason.PAUSED)
            );
            assertAction(savedAction(), ListingLifecycleActionType.PAUSED,
                    ListingStatus.ACTIVE, ListingStatus.PAUSED, LifecycleActorType.SELLER,
                    SELLER_ID);
        }

        @Test
        void resumeOwnListingRepublishesAndRecordsResume() {
            Listing listing = owned(pausedBy(PauseSource.SELLER, SELLER_ID));
            ListingPublishedEvent publishedEvent = mock(ListingPublishedEvent.class);

            when(eventMapper.toListingPublishedEvent(listing)).thenReturn(publishedEvent);

            listingService.resumeOwnListing(SELLER_ID, LISTING_ID);

            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            verify(eventPublisher).publishEvent(publishedEvent);
            assertAction(savedAction(), ListingLifecycleActionType.RESUMED, ListingStatus.PAUSED, ListingStatus.ACTIVE,
                    LifecycleActorType.SELLER, SELLER_ID);
        }

        //EDIT
        @Test
        void deleteOwnActiveListingUnpublishesIt() {
            Listing listing = owned(ListingFixtures.activeListing());

            listingService.deleteOwnListing(SELLER_ID, "Sold elsewhere", LISTING_ID);

            assertEquals(ListingStatus.DELETED, listing.getStatus());
            verify(eventPublisher).publishEvent(new ListingUnpublishedEvent(LISTING_ID, UnpublishReason.DELETED));

            ListingModerationAction action = savedAction();
            assertAction(action, ListingLifecycleActionType.DELETED, ListingStatus.ACTIVE, ListingStatus.DELETED,
                    LifecycleActorType.SELLER, SELLER_ID);
            assertEquals("Sold elsewhere", action.getReason());
        }

        @Test
        void deleteOwnDraftPublishesNothing() {
            Listing listing = owned(ListingFixtures.draftListing());

            listingService.deleteOwnListing(SELLER_ID, "Changed my mind", LISTING_ID);

            assertEquals(ListingStatus.DELETED, listing.getStatus());
            verifyNoInteractions(eventPublisher);

            assertAction(savedAction(), ListingLifecycleActionType.DELETED, ListingStatus.DRAFT, ListingStatus.DELETED,
                    LifecycleActorType.SELLER, SELLER_ID);
        }

        @Test
        void unverifiedSellerIsRejectedBeforeAnythingIsLoaded() {
            doThrow(new SellerNotVerifiedException("Only verified sellers can perform this operation"))
                    .when(sellerEligibility).requireVerifiedSeller(SELLER_ID);

            assertThrows(SellerNotVerifiedException.class, () ->
                    listingService.pauseOwnListing(SELLER_ID, LISTING_ID, "Test pause"));

            verifyNoInteractions(listingRepository, eventPublisher, moderationActionRepository);
        }

        @Test
        void listingOfAnotherSellerIsNotFound() {
            assertThrows(ListingNotFoundException.class,
                    () -> listingService.pauseOwnListing(SELLER_ID, LISTING_ID, "Test pause"));

            verifyNoInteractions(eventPublisher, moderationActionRepository);
        }
    }

    @Nested
    class UpdateOwnListing {
        @Test
        void stockChangeOnActiveListingPublishedUpdateAndRecordsNothing() {
            Listing listing = owned(ListingFixtures.activeListing());
            ListingUpdatedEvent updatedEvent = mock(ListingUpdatedEvent.class);
            when(eventMapper.toListingUpdatedEvent(listing)).thenReturn(updatedEvent);

            listingService.updateOwnListing(SELLER_ID, LISTING_ID, stockOnly(25L));

            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            assertEquals(25L, listing.getQuantityInStock());
            verify(listingRepository).flush();
            verify(eventPublisher).publishEvent(updatedEvent);
            verifyNoInteractions(moderationActionRepository);
        }

        @Test
        void sensitiveChangeOnActiveListingUnpublishesItAndRecordsReviewNeeded() {
            Listing listing = owned(ListingFixtures.activeListing());
            listingService.updateOwnListing(SELLER_ID, LISTING_ID, titleOnly("Cheap WoW gold 20k"));

            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
            assertEquals("Cheap WoW gold 20k", listing.getTitle());
            assertEquals("cheap wow gold 20k", listing.getTitleKey());

            verify(eventPublisher).publishEvent(new ListingUnpublishedEvent(LISTING_ID, UnpublishReason.REQUIRES_REVIEW));

            assertAction(savedAction(), ListingLifecycleActionType.EDITED_REQUIRES_REVIEW, ListingStatus.ACTIVE, ListingStatus.PENDING_REVIEW,
                    LifecycleActorType.SELLER, SELLER_ID);
        }

        @Test
        void editingDraftRecordsNothing() {
            Listing listing = owned(ListingFixtures.draftListing());

            listingService.updateOwnListing(SELLER_ID, LISTING_ID, titleOnly("Cheap WoW gold 20k"));

            assertEquals(ListingStatus.DRAFT, listing.getStatus());
            verify(listingRepository).flush();
            verifyNoInteractions(eventPublisher, moderationActionRepository);
        }

        @Test
        void editingRejectedListingRecordsEditAfterRejection() {
            Listing rejected = ListingFixtures.pendingReviewListing();
            rejected.reject(ADMIN_ID, PAUSED_AT, "Misleading title", PAUSED_AT);
            Listing listing = owned(rejected);

            listingService.updateOwnListing(SELLER_ID, LISTING_ID,
                    titleOnly("Cheap WoW gold 20k"));

            assertEquals(ListingStatus.DRAFT, listing.getStatus());
            verifyNoInteractions(eventPublisher);
            assertAction(savedAction(), ListingLifecycleActionType.EDITED_AFTER_REJECTION,
                    ListingStatus.REJECTED, ListingStatus.DRAFT, LifecycleActorType.SELLER,
                    SELLER_ID);
        }

        @Test
        void sensitiveEditOnSellerPausedListingRecordsEditAfterPause() {
            Listing listing = owned(pausedBy(PauseSource.SELLER, SELLER_ID));

            listingService.updateOwnListing(SELLER_ID, LISTING_ID,
                    titleOnly("Cheap WoW gold 20k"));

            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
            verifyNoInteractions(eventPublisher);

            assertAction(savedAction(), ListingLifecycleActionType.EDITED_AFTER_PAUSE,
                    ListingStatus.PAUSED, ListingStatus.PENDING_REVIEW, LifecycleActorType.SELLER,
                    SELLER_ID);

        }

        @Test
        void unchangedUpdateDoesNotFlushPublishOrRecord() {
            Listing listing = owned(ListingFixtures.activeListing());
            ListingDTO dto = mock(ListingDTO.class);
            when(storeMapper.toDto(listing)).thenReturn(dto);

            ListingDTO result = listingService.updateOwnListing(SELLER_ID, LISTING_ID, noChanges());

            assertSame(dto, result);
            verify(listingRepository, never()).flush();
            verifyNoInteractions(eventPublisher, moderationActionRepository);
        }

        @Test
        void duplicateOfferIsRejectedBeforeTheListingIsChanged() {
            Listing listing = owned(ListingFixtures.activeListing());

            when(listingRepository.existsBySeller_IdAndProduct_IdAndCategory_IdAndPlatform_IdAndRegion_IdAndTitleKeyAndIdNotAndStatusNot(
                    eq(SELLER_ID), any(), any(), any(), any(), eq("cheap wow gold 20k"), eq(LISTING_ID),
                    eq(ListingStatus.DELETED)
            )).thenReturn(true);

            assertThrows(DuplicateListingException.class, () -> listingService
                    .updateOwnListing(SELLER_ID, LISTING_ID, titleOnly("Cheap WoW gold 20k")));

            assertEquals(ListingFixtures.TITLE, listing.getTitle());
            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            verify(listingRepository, never()).flush();
            verifyNoInteractions(eventPublisher, moderationActionRepository);
        }

        @Test
        void fingerprintViolationOnFlushBecomesDuplicateListingException() {
            owned(ListingFixtures.activeListing());
            DataIntegrityViolationException violationException = violationOf(FINGERPRINT_CONSTRAINT);
            doThrow(violationException).when(listingRepository).flush();

            DuplicateListingException thrown = assertThrows(DuplicateListingException.class, () ->
                    listingService.updateOwnListing(SELLER_ID, LISTING_ID, titleOnly("Cheap WoW gold 20k")));

            assertSame(violationException, thrown.getCause());
            verifyNoInteractions(eventPublisher, moderationActionRepository);
        }

        @Test
        void otherConstraintViolationOnFlushIsRethrownUnchanged() {
            owned(ListingFixtures.activeListing());
            DataIntegrityViolationException violationException =
                    violationOf("fk_some_other_constraint");
            doThrow(violationException).when(listingRepository).flush();

            DataIntegrityViolationException thrown = assertThrows(DataIntegrityViolationException.class, () ->
                    listingService.updateOwnListing(SELLER_ID, LISTING_ID, titleOnly("Cheap WoW gold 20k")));

            assertSame(violationException, thrown);
        }
    }

    @Nested
    class CreateDraftListing {

        private static final Long PRODUCT_ID = 10L;
        private static final Long CATEGORY_ID = 11L;
        private static final Long PLATFORM_ID = 12L;
        private static final Long REGION_ID = 13L;

        private User seller;
        private Product product;
        private Category category;
        private Platform platform;
        private Region region;

        @BeforeEach
        void buildCatalog() {
            seller = ListingFixtures.seller();
            product = ListingFixtures.product();
            ReflectionTestUtils.setField(product, "id", PRODUCT_ID);
            category = ListingFixtures.category(product);
            category.setId(CATEGORY_ID);
            platform = ListingFixtures.platform(product);
            platform.setId(PLATFORM_ID);
            region = ListingFixtures.region(product);
            region.setId(REGION_ID);
        }

        @Test
        void savesNormalizedDraftAndRecordsCreation() {
            stubCatalog();

            when(listingRepository.saveAndFlush(any(Listing.class))).thenAnswer(inv ->
                    inv.getArgument(0));
            ListingDTO dto = mock(ListingDTO.class);
            when(storeMapper.toDto(any(Listing.class))).thenReturn(dto);

            ListingDTO result = listingService.createDraftListing(createDto(" 10000 WoW     Gold  "), SELLER_ID);

            ArgumentCaptor<Listing> listingCaptor = ArgumentCaptor.forClass(Listing.class);

            verify(listingRepository).saveAndFlush(listingCaptor.capture());
            Listing saved = listingCaptor.getValue();

            assertEquals(ListingStatus.DRAFT, saved.getStatus());
            assertEquals("10000 WoW Gold", saved.getTitle());
            assertEquals("10000 wow gold", saved.getTitleKey());
            assertSame(seller, saved.getSeller());
            assertSame(product, saved.getProduct());
            assertEquals(NOW, saved.getCreatedAt());

            ListingModerationAction action = savedAction();
            assertAction(action, ListingLifecycleActionType.CREATED, null, ListingStatus.DRAFT,
                    LifecycleActorType.SELLER, SELLER_ID);

            assertSame(dto, result);
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void existingOfferIsRejectedBeforeSaving() {
            stubCatalog();
            when(listingRepository
                    .existsBySeller_IdAndProduct_IdAndCategory_IdAndPlatform_IdAndRegion_IdAndTitleKeyAndStatusNot(
                            SELLER_ID, PRODUCT_ID,
                            CATEGORY_ID, PLATFORM_ID, REGION_ID, "10000 wow gold", ListingStatus.DELETED))
                    .thenReturn(true);

            assertThrows(DuplicateListingException.class, () ->
                    listingService.createDraftListing(createDto("10000  WOW  gold"), SELLER_ID));

            verify(listingRepository, never()).saveAndFlush(any());
            verifyNoInteractions(moderationActionRepository);
        }

        @Test
        void fingerprintViolationOnSaveBecomesDuplicateListingException() {
            stubCatalog();
            DataIntegrityViolationException violationException = violationOf(FINGERPRINT_CONSTRAINT);

            when(listingRepository.saveAndFlush(any(Listing.class))).thenThrow(violationException);

            DuplicateListingException thrown = assertThrows(DuplicateListingException.class, () ->
                    listingService.createDraftListing(createDto(ListingFixtures.TITLE), SELLER_ID));

            assertSame(violationException, thrown.getCause());
            verifyNoInteractions(moderationActionRepository);
        }

        @Test
        void otherConstraintViolationOnSaveIsRethrownUnchanged() {
            stubCatalog();
            DataIntegrityViolationException violation = violationOf("fk_some_other_constraint");

            when(listingRepository.saveAndFlush(any(Listing.class))).thenThrow(violation);

            DataIntegrityViolationException thrown = assertThrows(DataIntegrityViolationException.class, () ->
                    listingService.createDraftListing(createDto(ListingFixtures.TITLE), SELLER_ID));

            assertSame(violation, thrown);
        }

        @Test
        void unknownProductIsRejected() {
            assertThrows(ProductNotFoundException.class, () ->
                    listingService.createDraftListing(createDto(ListingFixtures.TITLE), SELLER_ID));

            verify(listingRepository, never()).saveAndFlush(any());
        }

        @Test
        void categoryOfAnotherProductIsRejected() {
            when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

            assertThrows(CategoryMismatchException.class, () ->
                    listingService.createDraftListing(createDto(ListingFixtures.TITLE), SELLER_ID));

            verify(listingRepository, never()).saveAndFlush(any());
        }

        private void stubCatalog() {
            when(userDirectory.referenceTo(SELLER_ID)).thenReturn(seller);
            when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
            when(categoryRepository.findByIdAndProduct_Id(CATEGORY_ID, PRODUCT_ID)).thenReturn(Optional.of(category));
            when(platformRepository.findByIdAndProduct_Id(PLATFORM_ID, PRODUCT_ID)).thenReturn(Optional.of(platform));
            when(regionRepository.findByIdAndProduct_Id(REGION_ID, PRODUCT_ID)).thenReturn(Optional.of(region));
        }

        private CreateListingDTO createDto(String title) {
            return new CreateListingDTO(CATEGORY_ID, PRODUCT_ID, title, ListingFixtures.DESCRIPTION,
                    ListingFixtures.PRICE, ListingFixtures.STOCK, PLATFORM_ID, REGION_ID,
                    ListingFixtures.LISTING_TYPE);
        }
    }


//    pauseListing by admin = active = ListingUnpublishedEvent(id, PAUSED) = PAUSED, actor ADMIN
//    deleteOwnListing on an active one = active = ListingUnpublishedEvent(id, DELETED) = DELETED
//    deleteOwnListing as a draft = draft = none = DELETED

    //    HELPERS

    private Listing ownedNoUpdate(Listing listing) {
        when(listingRepository.findByIdAndSeller_IdAndStatusNot(LISTING_ID, SELLER_ID, ListingStatus.DELETED)).thenReturn(Optional.of(listing));
        return listing;
    }

    private Listing owned(Listing listing) {
        when(listingRepository.findByIdAndSellerIdForUpdate(LISTING_ID, SELLER_ID)).thenReturn(Optional.of(listing));
        return listing;
    }

    private Listing moderated(Listing listing) {
        when(listingRepository.findByIdForUpdate(LISTING_ID)).thenReturn(Optional.of(listing));
        return listing;
    }

    private static Listing pausedBy(PauseSource source, UUID actorId) {
        Listing listing = ListingFixtures.activeListing();
        listing.pause(source, actorId, "Paused for the test", PAUSED_AT);
        return listing;
    }

    private ListingModerationAction savedAction() {
        ArgumentCaptor<ListingModerationAction> captor = ArgumentCaptor
                .forClass(ListingModerationAction.class);
        verify(moderationActionRepository).save(captor.capture());
        return captor.getValue();
    }

    private static void assertAction(ListingModerationAction action,
                                     ListingLifecycleActionType type,
                                     ListingStatus from, ListingStatus to,
                                     LifecycleActorType actorType, UUID actorId) {
        assertEquals(type, action.getActionType());
        assertEquals(from, action.getFromStatus());
        assertEquals(to, action.getToStatus());
        assertEquals(actorType, action.getActorType());
        assertEquals(actorId, action.getActorId());
    }

    private static DataIntegrityViolationException violationOf(String constraintName) {
        return new DataIntegrityViolationException("constraint violated",
                new ConstraintViolationException("constraint violated", new SQLException(), constraintName));
    }

    private static UpdateListingDTO titleOnly(String title) {
        return new UpdateListingDTO(title, null, null, null, null, null);
    }

    private static UpdateListingDTO stockOnly(Long stock) {
        return new UpdateListingDTO(null, null, null, null, null, stock);
    }

    private static UpdateListingDTO noChanges() {
        return new UpdateListingDTO(null, null, null, null, null, null);
    }
}
