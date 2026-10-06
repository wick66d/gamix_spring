package com.wick66d.gamix_spring.store.listing.entities.moderation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ListingModerationActionRepository extends JpaRepository<ListingModerationAction, UUID> {
List<ListingModerationAction> findByListing_IdOrderByOccurredAtAscIdAsc(Long listingId);

}
