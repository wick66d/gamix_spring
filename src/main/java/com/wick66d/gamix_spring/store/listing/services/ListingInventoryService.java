package com.wick66d.gamix_spring.store.listing.services;

import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.exception.ListingUnavailableException;
import com.wick66d.gamix_spring.seller.SellerEligibility;
import com.wick66d.gamix_spring.seller.SellerProfileRepository;
import com.wick66d.gamix_spring.store.ListingInventory;
import com.wick66d.gamix_spring.store.ListingReservation;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.ListingType;
import com.wick66d.gamix_spring.store.events.ListingInventoryChangedEvent;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCode;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeRepository;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeStatus;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(propagation = Propagation.MANDATORY)
class ListingInventoryService implements ListingInventory {
    private final DeliveryCodeRepository codeRepository;
    private final ListingRepository listingRepository;
    private final SellerEligibility sellerEligibility;
    private final ApplicationEventPublisher events;
    private final SellerProfileRepository sellerProfileRepository;

    ListingInventoryService(DeliveryCodeRepository codeRepository, ListingRepository listingRepository, SellerEligibility sellerEligibility, ApplicationEventPublisher events, SellerProfileRepository sellerProfileRepository) {
        this.codeRepository = codeRepository;
        this.listingRepository = listingRepository;
        this.sellerEligibility = sellerEligibility;
        this.events = events;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Override
    public ListingReservation reserve(Long listingId, long quantity, Instant now) {
        Listing listing = listingRepository.findByIdForUpdate(listingId)
                .orElseThrow(() -> new ListingNotFoundException("The listing hasn't been found"));
        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new ListingUnavailableException("This listing is not active");
        }
        UUID reservationId = UUID.randomUUID();
        listing.reserveStock(reservationId, quantity, now);

        events.publishEvent(new ListingInventoryChangedEvent(listingId, listing.getQuantityInStock(), listing.getInventoryStatus()));

        return toReservation(reservationId, listing);
    }

    @Override
    public void release(Long listingId, UUID reservationId, Instant now) {
        Listing listing = listingRepository.findByIdForUpdate(listingId)
                .orElseThrow(() -> new ListingNotFoundException("The specified listing hasn't been found"));

        listing.releaseStock(reservationId, now);

        events.publishEvent(new ListingInventoryChangedEvent(listingId, listing.getQuantityInStock(), listing.getInventoryStatus()));
    }

    @Override
    public void consume(Long listingId, UUID reservationId, Instant now) {
        Listing listing = listingRepository.findByIdForUpdate(listingId)
                .orElseThrow(() -> new ListingNotFoundException("The specified listing hasn't been found"));

        Long quantity = listing.consumeReservation(reservationId, now);
        if (listing.getListingType() == ListingType.AUTODELIVERY) {
            List<DeliveryCode> codes = codeRepository.findByListing_IdAndStatusOrderByCreatedAtAsc(listing.getId(), DeliveryCodeStatus.AVAILABLE,
                    Limit.of(Math.toIntExact(quantity)));
            if (codes.size() < quantity) {
                throw new IllegalStateException("Listing stock and request doesn't match");
            }
            for (DeliveryCode code : codes) {
                code.deliverTo(reservationId, now);
            }
        }
    }

    @Override
    public boolean isPayable(Long listingId) {
        Listing listing = listingRepository.findByIdForUpdate(listingId).orElseThrow(() ->
                new ListingNotFoundException("The specified listing was not found"));

        return listing.acceptsPayment() &&
                sellerEligibility.canSell(listing.getSeller().getId());
    }


    public ListingReservation toReservation(UUID reservationId, Listing listing) {
        return new ListingReservation(reservationId, listing.getId(),
                listing.getTitle(), listing.getSeller().getId(),
                listing.getSeller().getUsername(),
                listing.getProduct().getId(), listing.getProduct().getName(),
                listing.getCategory().getId(), listing.getCategory().getName(),
                listing.getPlatform().getId(), listing.getPlatform().getName(),
                listing.getRegion().getId(), listing.getRegion().getName(),
                listing.getListingType(), listing.getPrice()
        );
    }
}
