package com.wick66d.gamix_spring.store.listing.services;

import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.exception.ListingUnavailableException;
import com.wick66d.gamix_spring.store.ListingInventory;
import com.wick66d.gamix_spring.store.ListingReservation;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.events.ListingInventoryChangedEvent;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Transactional(propagation = Propagation.MANDATORY)
class ListingInventoryService implements ListingInventory {

    private final ListingRepository listingRepository;
    private final ApplicationEventPublisher events;

    ListingInventoryService(ListingRepository listingRepository, ApplicationEventPublisher events) {
        this.listingRepository = listingRepository;
        this.events = events;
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

        listing.consumeReservation(reservationId, now);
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
