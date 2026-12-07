package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.exception.InvalidListingDetailsException;
import com.wick66d.gamix_spring.exception.InvalidListingTransitionException;
import com.wick66d.gamix_spring.exception.InvalidPurchaseQuantityException;
import com.wick66d.gamix_spring.store.*;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.entities.UpdateListingDetails;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
public class ListingTest {
    private static final Instant NOW = Instant.parse("2026-08-30T12:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(3600);

    private static final UUID SELLER_ID = ListingFixtures.SELLER_ID;
    private static final UUID ADMIN_ID = ListingFixtures.ADMIN_ID;
    private static final UUID OTHER_SELLER_ID = UUID
            .fromString("80000000-0000-0000-0000-000000000008");

    @Nested
    class CreateDraft {
        @Test
        void startAsDraftWithTheGivenDetails() {
            Listing listing = ListingFixtures.draftListing();

            assertEquals(ListingStatus.DRAFT, listing.getStatus());
            assertEquals(ListingFixtures.TITLE, listing.getTitle());
            assertEquals("10000 wow gold", listing.getTitleKey());
            assertEquals(ListingFixtures.PRICE, listing.getPrice());
            assertEquals(ListingFixtures.STOCK, listing.getQuantityInStock());
            assertNull(listing.getSubmittedAt());
        }

        @Test
        void noStartAsDraftWithLessThanMinimumPrice() {
            assertThrows(InvalidListingDetailsException.class, ListingFixtures::draftListingBelowMinimum);
        }

        @Test
        void startAsDraftWithEqualToMinimumPrice() {
            Listing listing = ListingFixtures.draftEqualToMinimumListing();

            assertEquals(ListingStatus.DRAFT, listing.getStatus());
            assertEquals(ListingFixtures.TITLE, listing.getTitle());
            assertEquals("10000 wow gold", listing.getTitleKey());
            assertEquals(ListingFixtures.MINIMUM_PRICE, listing.getPrice());
            assertEquals(ListingFixtures.STOCK, listing.getQuantityInStock());
            assertNull(listing.getSubmittedAt());
        }

        @Test
        void copiesMarketTypeFromProduct() {
            Listing listing = ListingFixtures.draftListing();

            assertEquals(MarketType.INGAME, listing.getMarketType());
        }

        @Test
        void isAvailableWhenStockIsPositive() {
            Listing listing = ListingFixtures.draftListing();

            assertEquals(InventoryStatus.AVAILABLE, listing.getInventoryStatus());
        }

        @Test
        void isSoldOutWhenStockIsZero() {
            Listing listing = ListingFixtures.activeListing(1L, ListingFixtures.PRICE);

            listing.reserveStock(UUID.randomUUID(), 1L, NOW);

            assertEquals(0, listing.getQuantityInStock());
            assertEquals(InventoryStatus.SOLD_OUT, listing.getInventoryStatus());
        }

        @Test
        void rejectsNonPositivePrice() {
            assertThrows(InvalidListingDetailsException.class,
                    () -> ListingFixtures.activeListing(ListingFixtures.STOCK, BigDecimal.ZERO));
        }

    }

    @Nested
    class SubmitForReview {
        @Test
        void movesDraftToPendingReview() {
            Listing listing = ListingFixtures.draftListing();

            listing.submitForReview(NOW, NOW);
            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
            assertEquals(NOW, listing.getSubmittedAt());
            assertEquals(NOW, listing.getLastUpdatedAt());
        }

        @Test
        void rejectsListingAlreadyUnderReview() {
            Listing listing = ListingFixtures.pendingReviewListing();
            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.submitForReview(NOW, NOW));
        }

        @Test
        void rejectsActiveListing() {
            Listing listing = ListingFixtures.activeListing();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.submitForReview(NOW, NOW));
            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
        }
    }

    @Nested
    class Approve {
        @Test
        void movesPendingReviewToActiveAndRecordsApprover() {
            Listing listing = ListingFixtures.pendingReviewListing();

            listing.approve(ADMIN_ID, NOW, NOW);

            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            assertEquals(ADMIN_ID, listing.getLastApprovedBy());
            assertEquals(NOW, listing.getLastApprovedAt());
        }

        @Test
        void rejectsDraftListing() {
            Listing listing = ListingFixtures.draftListing();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.approve(ADMIN_ID, NOW, NOW));
            assertEquals(ListingStatus.DRAFT, listing.getStatus());
            assertNull(listing.getLastApprovedBy());
        }

        @Test
        void rejectsAlreadyActiveListing() {
            Listing listing = ListingFixtures.activeListing();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.approve(ADMIN_ID, NOW, NOW));
        }
    }

    @Nested
    class Reject {
        @Test
        void movesPendingReviewToRejectedAndRecordsReason() {
            Listing listing = ListingFixtures.pendingReviewListing();

            listing.reject(ADMIN_ID, NOW, "Misleading title", NOW);

            assertEquals(ListingStatus.REJECTED, listing.getStatus());
            assertEquals(ADMIN_ID, listing.getLastRejectedBy());
            assertEquals(NOW, listing.getLastRejectedAt());
            assertEquals("Misleading title", listing.getLastRejectionReason());
        }

        @Test
        void rejectsDraftListing() {
            Listing listing = ListingFixtures.draftListing();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.reject(ADMIN_ID, NOW, "Reason", NOW));
        }

        @Test
        void rejectsActiveListing() {
            Listing listing = ListingFixtures.activeListing();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.reject(ADMIN_ID, NOW, "Reason", NOW));
            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
        }
    }

    @Nested
    class Pause {
        @Test
        void movesActiveToPausedAndRecordsWhoAndWhy() {
            Listing listing = ListingFixtures.activeListing();

            listing.pause(PauseSource.SELLER, SELLER_ID, "On holiday", NOW);

            assertEquals(ListingStatus.PAUSED, listing.getStatus());
            assertEquals(PauseSource.SELLER, listing.getLastPauseSource());
            assertEquals(SELLER_ID, listing.getLastPausedBy());
            assertEquals("On holiday", listing.getLastPauseReason());
            assertEquals(NOW, listing.getLastPausedAt());
        }

        @Test
        void rejectsDraftListing() {
            Listing listing = ListingFixtures.draftListing();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.pause(PauseSource.SELLER, SELLER_ID, "Reason", NOW));
        }

        @Test
        void rejectsAlreadyPausedListing() {
            Listing listing = pausedBySeller();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.pause(PauseSource.ADMIN, ADMIN_ID, "Reason", LATER));
            assertEquals(PauseSource.SELLER, listing.getLastPauseSource());
        }
    }

    @Nested
    class Resume {
        @Test
        void sellerCanResumeTheirOwnPause() {
            Listing listing = pausedBySeller();

            listing.resumeBySeller(SELLER_ID, LATER);

            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            assertEquals(LATER, listing.getLastResumedAt());
        }

        @Test
        void sellerCannotResumeListingPausedByAdmin() {
            Listing listing = pausedByAdmin();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.resumeBySeller(SELLER_ID, LATER));

            assertEquals(ListingStatus.PAUSED, listing.getStatus());
        }

        @Test
        void anotherSellerCannotResumeThePause() {
            Listing listing = pausedBySeller();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.resumeBySeller(OTHER_SELLER_ID, LATER));

            assertEquals(ListingStatus.PAUSED, listing.getStatus());
        }

        @Test
        void sellerCannotResumeListingThatIsNotPaused() {
            Listing listing = ListingFixtures.activeListing();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.resumeBySeller(SELLER_ID, LATER));

        }

        @Test
        void adminCanResumeListingPausedByAdmin() {
            Listing listing = pausedByAdmin();

            listing.resumeByAdmin(ADMIN_ID, LATER);

            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            assertEquals(ADMIN_ID, listing.getLastResumedBy());
            assertEquals(LATER, listing.getLastResumedAt());
        }

        @Test
        void adminCanResumeListingPausedBySeller() {
            Listing listing = pausedBySeller();

            listing.resumeByAdmin(ADMIN_ID, LATER);

            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            assertEquals(ADMIN_ID, listing.getLastResumedBy());
            assertEquals(LATER, listing.getLastResumedAt());

        }

        @Test
        void adminCannotResumeListingThatIsNotPaused() {
            Listing listing = ListingFixtures.draftListing();

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.resumeByAdmin(ADMIN_ID, LATER));
        }
    }

    @Nested
    class MarkDeleted {
        @Test
        void sellerCanDeleteDraftAndDeletionIsRecorded() {
            Listing listing = ListingFixtures.draftListing();

            listing.markDeleted(DeleteSource.SELLER, SELLER_ID, "No longer selling", NOW);

            assertEquals(ListingStatus.DELETED, listing.getStatus());
            assertEquals(DeleteSource.SELLER, listing.getLastDeleteSource());
            assertEquals(SELLER_ID, listing.getLastDeletedBy());
            assertEquals("No longer selling", listing.getLastDeletionReason());
            assertEquals(NOW, listing.getLastDeletedAt());
        }

        @Test
        void sellerCanDeleteActiveListing() {
            Listing listing = ListingFixtures.activeListing();

            listing.markDeleted(DeleteSource.SELLER, SELLER_ID, "Sold elsewhere", NOW);

            assertEquals(ListingStatus.DELETED, listing.getStatus());
        }

        @Test
        void sellerCannotDeleteListingUnderReview() {
            Listing listing = ListingFixtures.pendingReviewListing();

            assertThrows(InvalidListingTransitionException.class, () ->
                    listing.markDeleted(DeleteSource.SELLER, SELLER_ID,
                            "Reason", NOW));

            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
        }

        @Test
        void adminCanDeleteListingUnderReview() {
            Listing listing = ListingFixtures.pendingReviewListing();

            listing.markDeleted(DeleteSource.ADMIN, ADMIN_ID, "Violates policy", NOW);

            assertEquals(ListingStatus.DELETED, listing.getStatus());
            assertEquals(DeleteSource.ADMIN, listing.getLastDeleteSource());
        }

        @Test
        void cannotDeleteTwice() {
            Listing listing = ListingFixtures.activeListing();

            listing.markDeleted(DeleteSource.SELLER, SELLER_ID, "First", NOW);

            assertThrows(InvalidListingTransitionException.class, () -> listing.markDeleted(DeleteSource.ADMIN, ADMIN_ID,
                    "Second", LATER));
            assertEquals("First", listing.getLastDeletionReason());
        }
    }

    @Nested
    class UpdateDetails {
        @Test
        void titleChangeSendsActiveListingBackToReview() {
            Listing listing = ListingFixtures.activeListing();

            boolean changed = listing.updateDetails(title("Cheap WoW gold 20k", "cheap wow gold 20k"), ListingFixtures.minimumPricePolicy, LATER);

            assertTrue(changed);
            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
            assertEquals("Cheap WoW gold 20k", listing.getTitle());
            assertEquals("cheap wow gold 20k", listing.getTitleKey());
            assertEquals(LATER, listing.getLastUpdatedAt());
        }

        @Test
        void descriptionChangeSendsActiveListingBackToReview() {
            Listing listing = ListingFixtures.activeListing();

            listing.updateDetails(description("A completely new description"), ListingFixtures.minimumPricePolicy, LATER);

            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
            assertEquals("A completely new description", listing.getDescription());
        }

        @Test
        void stockChangeKeepsActiveListingActive() {
            Listing listing = ListingFixtures.activeListing();

            boolean changed = listing.updateDetails(stock(25L), ListingFixtures.minimumPricePolicy, LATER);

            assertTrue(changed);
            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            assertEquals(25L, listing.getQuantityInStock());
        }

        @Test
        void stockChangeToZeroMarksSoldOutAndBackMarksAvailable() {
            Listing listing = ListingFixtures.activeListing();

            listing.updateDetails(stock(0L), ListingFixtures.minimumPricePolicy, LATER);
            assertEquals(InventoryStatus.SOLD_OUT, listing.getInventoryStatus());

            listing.updateDetails(stock(5L), ListingFixtures.minimumPricePolicy, LATER);
            assertEquals(InventoryStatus.AVAILABLE, listing.getInventoryStatus());
        }

        @Test
        void smallPriceChangeKeepsActiveListingActive() {
            Listing listing = ListingFixtures.activeListing(); //price 10.00
            listing.updateDetails(price("10.50"), ListingFixtures.minimumPricePolicy, LATER); //5%

            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            assertEquals(new BigDecimal("10.50"), listing.getPrice());
        }

        @Test
        void largePriceChangeSendsActiveListingBackToReview() {
            Listing listing = ListingFixtures.activeListing(); //price 10.00
            listing.updateDetails(price("12.00"), ListingFixtures.minimumPricePolicy, LATER); //20%

            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
            assertEquals(new BigDecimal("12.00"), listing.getPrice());
        }

        @Test
        void lessThanMinimumPriceChangeThrows() {
            Listing listing = ListingFixtures.activeListing();
            assertThrows(InvalidListingDetailsException.class, () -> listing.updateDetails(price("0.08"), ListingFixtures.minimumPricePolicy, LATER));
        }

        @Test
        void platformChangeSendsActiveListingBackToReview() {
            Listing listing = ListingFixtures.activeListing();
            Platform xbox = new Platform("Xbox", listing.getProduct());
            xbox.setId(2L);

            listing.updateDetails(platform(xbox), ListingFixtures.minimumPricePolicy, LATER);

            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
            assertSame(xbox, listing.getPlatform());
        }

        @Test
        void regionChangeSendsActiveListingBackToReview() {
            Listing listing = ListingFixtures.activeListing();
            Region eu = new Region("EU", listing.getProduct());
            eu.setId(2L);

            listing.updateDetails(region(eu), ListingFixtures.minimumPricePolicy, LATER);

            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
            assertSame(eu, listing.getRegion());
        }

        @Test
        void rejectsPlatformThatBelongsToAnotherProduct() {
            Listing listing = ListingFixtures.activeListing();

            ReflectionTestUtils.setField(listing.getProduct(), "id", 1L);

            Product otherProduct = ListingFixtures.product();
            ReflectionTestUtils.setField(listing.getProduct(), "id", 2L);
            Platform foreignPlatform = new Platform("Xbox", otherProduct);
            foreignPlatform.setId(2L);

            assertThrows(IllegalArgumentException.class, () ->
                    listing.updateDetails(platform(foreignPlatform), ListingFixtures.minimumPricePolicy, LATER));
        }

        @Test
        void returnsFalseAndChangesNothingWhenValuesAreTheSame() {
            Listing listing = ListingFixtures.activeListing();
            Instant updatedBefore = listing.getLastUpdatedAt();

            UpdateListingDetails sameValues = new UpdateListingDetails(
                    listing.getTitle(),
                    listing.getTitleKey(),
                    listing.getDescription(),
                    new BigDecimal("10.00"),
                    listing.getQuantityInStock(),
                    null,
                    null
            );

            boolean changed = listing.updateDetails(sameValues, ListingFixtures.minimumPricePolicy, LATER);

            assertFalse(changed);
            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
            assertEquals(updatedBefore, listing.getLastUpdatedAt());
        }

        @Test
        void returnsFalseWhenNothingIsProvided() {
            Listing listing = ListingFixtures.activeListing();

            boolean changed = listing.updateDetails(nothing(), ListingFixtures.minimumPricePolicy, LATER);

            assertFalse(changed);
            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
        }

        @Test
        void editingDraftKeepsItDraft() {
            Listing listing = ListingFixtures.draftListing();

            listing.updateDetails(title("Cheap WoW gold 20k", "cheap wow gold 20k"), ListingFixtures.minimumPricePolicy, LATER);

            assertEquals(ListingStatus.DRAFT, listing.getStatus());
        }

        @Test
        void editingRejectedListingReturnsItToDraftAndClearsRejection() {
            Listing listing = rejected();

            listing.updateDetails(description("Fixed the description"), ListingFixtures.minimumPricePolicy, LATER);

            assertEquals(ListingStatus.DRAFT, listing.getStatus());
            assertNull(listing.getLastRejectedBy());
            assertNull(listing.getLastRejectedAt());
            assertNull(listing.getLastRejectionReason());
        }

        @Test
        void sensitiveEditOnSellerPausedListingSendsItToReview() {
            Listing listing = pausedBySeller();

            listing.updateDetails(description("Updated while paused"), ListingFixtures.minimumPricePolicy, LATER);

            assertEquals(ListingStatus.PENDING_REVIEW, listing.getStatus());
        }

        @Test
        void stockEditOnSellerPausedListingKeepsItPaused() {
            Listing listing = pausedBySeller();

            listing.updateDetails(stock(3L), ListingFixtures.minimumPricePolicy, LATER);

            assertEquals(ListingStatus.PAUSED, listing.getStatus());
        }

        @Test
        void cannotEditListingUnderReview() {
            Listing listing = ListingFixtures.pendingReviewListing();

            assertThrows(InvalidListingTransitionException.class, () ->
                    listing.updateDetails(stock(3L), ListingFixtures.minimumPricePolicy, LATER));

            assertEquals(ListingFixtures.STOCK, listing.getQuantityInStock());
        }

        @Test
        void cannotEditListingPausedByAdmin() {
            Listing listing = pausedByAdmin();

            assertThrows(InvalidListingTransitionException.class, () ->
                    listing.updateDetails(stock(3L), ListingFixtures.minimumPricePolicy, LATER));
        }

        @Test
        void cannotEditDeletedListing() {
            Listing listing = ListingFixtures.activeListing();
            listing.markDeleted(DeleteSource.SELLER, SELLER_ID, "Gone", NOW);

            assertThrows(InvalidListingTransitionException.class,
                    () -> listing.updateDetails(stock(3L), ListingFixtures.minimumPricePolicy, LATER));
        }
    }

    @Nested
    class Reservations {
        @Test
        void reserveReducesStockAndStoresTheReservation() {
            Listing listing = ListingFixtures.activeListing();
            UUID reservationId = UUID.randomUUID();

            listing.reserveStock(reservationId, 3L, NOW);

            assertEquals(ListingFixtures.STOCK - 3, listing.getQuantityInStock());
            assertEquals(3L, listing.getActiveReservations().get(reservationId));
            assertEquals(InventoryStatus.AVAILABLE, listing.getInventoryStatus());
        }

        @Test
        void reservingAllStockMarksListingSoldOut() {
            Listing listing = ListingFixtures.activeListing();

            listing.reserveStock(UUID.randomUUID(), ListingFixtures.STOCK, NOW);

            assertEquals(0L, listing.getQuantityInStock());
            assertEquals(InventoryStatus.SOLD_OUT, listing.getInventoryStatus());
            assertEquals(ListingStatus.ACTIVE, listing.getStatus());
        }

        @Test
        void rejectsQuantityLargerThanStock() {
            Listing listing = ListingFixtures.activeListing();

            assertThrows(InvalidPurchaseQuantityException.class, () ->
                    listing.reserveStock(UUID.randomUUID(), ListingFixtures.STOCK + 1, NOW));

            assertEquals(ListingFixtures.STOCK, listing.getQuantityInStock());

            assertTrue(listing.getActiveReservations().isEmpty());
        }

        @Test
        void rejectsZeroQuantity() {
            Listing listing = ListingFixtures.activeListing();

            assertThrows(InvalidPurchaseQuantityException.class, () ->
                    listing.reserveStock(UUID.randomUUID(), 0L, NOW));
        }

        @Test
        void cannotReserveOnListingThatIsNotActive() {
            Listing listing = ListingFixtures.draftListing();

            assertThrows(InvalidListingTransitionException.class, () ->
                    listing.reserveStock(UUID.randomUUID(), 1L, NOW));
        }

        @Test
        void cannotReuseAReservationId() {
            Listing listing = ListingFixtures.activeListing();
            UUID reservationId = UUID.randomUUID();
            listing.reserveStock(reservationId, 1L, NOW);

            assertThrows(IllegalStateException.class,
                    () -> listing.reserveStock(reservationId, 1L, NOW));

            assertEquals(ListingFixtures.STOCK - 1, listing.getQuantityInStock());
        }

        @Test
        void releaseRestoresStockAndMakesSoldOutListingAvailableAgain() {
            Listing listing = ListingFixtures.activeListing();
            UUID reservationId = UUID.randomUUID();
            listing.reserveStock(reservationId, ListingFixtures.STOCK, NOW);
            assertEquals(InventoryStatus.SOLD_OUT, listing.getInventoryStatus());

            listing.releaseStock(reservationId, LATER);

            assertEquals(ListingFixtures.STOCK, listing.getQuantityInStock());
            assertEquals(InventoryStatus.AVAILABLE, listing.getInventoryStatus());
            assertFalse(listing.getActiveReservations().containsKey(reservationId));
        }

        @Test
        void releaseOnlyReturnsThatReservationsQuantity() {
            Listing listing = ListingFixtures.activeListing();
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            listing.reserveStock(first, 2L, NOW);
            listing.reserveStock(second, 3L, NOW);

            listing.releaseStock(first, LATER);

            assertEquals(ListingFixtures.STOCK - 3, listing.getQuantityInStock());
            assertTrue(listing.getActiveReservations().containsKey(second));
        }

        @Test
        void cannotReleaseUnknownReservation() {
            Listing listing = ListingFixtures.activeListing();

            assertThrows(IllegalStateException.class, () ->
                    listing.releaseStock(UUID.randomUUID(), NOW));
            assertEquals(ListingFixtures.STOCK, listing.getQuantityInStock());
        }

        @Test
        void consumeRemovesReservationWithoutGivingStockBack() {
            Listing listing = ListingFixtures.activeListing();
            UUID reservationId = UUID.randomUUID();

            listing.reserveStock(reservationId, 4L, NOW);
            listing.consumeReservation(reservationId, LATER);

            assertEquals(ListingFixtures.STOCK - 4, listing.getQuantityInStock());
            assertFalse(listing.getActiveReservations().containsKey(reservationId));
        }

        @Test
        void cannotConsumeUnknownReservation() {
            Listing listing = ListingFixtures.activeListing();

            assertThrows(InvalidListingTransitionException.class, () ->
                    listing.consumeReservation(UUID.randomUUID(), NOW));
        }
    }

    //Helpers

    //    Listing states that aren't in ListingFixtures
    private static Listing pausedBySeller() {
        Listing listing = ListingFixtures.activeListing();
        listing.pause(PauseSource.SELLER, SELLER_ID, "On holiday", NOW);
        return listing;
    }

    private static Listing pausedByAdmin() {
        Listing listing = ListingFixtures.activeListing();
        listing.pause(PauseSource.ADMIN, ADMIN_ID, "Under investigation", NOW);
        return listing;
    }

    private static Listing rejected() {
        Listing listing = ListingFixtures.pendingReviewListing();
        listing.reject(ADMIN_ID, NOW, "Misleading title", NOW);
        return listing;
    }

    //    UpdateListingDetails entities with one changed property
    private static UpdateListingDetails title(String title, String titleKey) {
        return new UpdateListingDetails(title, titleKey, null,
                null, null, null, null);
    }

    private static UpdateListingDetails description(String description) {
        return new UpdateListingDetails(null, null,
                description, null, null, null, null);
    }

    private static UpdateListingDetails price(String price) {
        return new UpdateListingDetails(null, null,
                null, new BigDecimal(price), null, null, null);
    }

    private static UpdateListingDetails stock(long stock) {
        return new UpdateListingDetails(null, null,
                null, null, stock, null, null);
    }

    private static UpdateListingDetails platform(Platform platform) {
        return new UpdateListingDetails(null, null,
                null, null, null, platform, null);
    }

    private static UpdateListingDetails region(Region region) {
        return new UpdateListingDetails(null, null,
                null, null, null, null, region);
    }

    private static UpdateListingDetails nothing() {
        return new UpdateListingDetails(null, null,
                null, null, null, null, null);
    }
}
