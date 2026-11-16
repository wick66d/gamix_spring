package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.seller.SellerSuspendedEvent;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.PauseSource;
import com.wick66d.gamix_spring.store.UnpublishReason;
import com.wick66d.gamix_spring.store.events.ListingUnpublishedEvent;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.entities.moderation.LifecycleActorType;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingLifecycleActionType;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingModerationAction;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingModerationActionRepository;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class ListingSellerHandler {
    private final ListingRepository listingRepository;
    private final ListingModerationActionRepository moderationActionRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public ListingSellerHandler(ListingRepository listingRepository, ListingModerationActionRepository moderationActionRepository, ApplicationEventPublisher eventPublisher, Clock clock) {
        this.listingRepository = listingRepository;
        this.moderationActionRepository = moderationActionRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    public void on(SellerSuspendedEvent event) {
        List<Listing> listings = listingRepository.findAllBySellerIdAndStatusForUpdate(event.sellerId(), ListingStatus.ACTIVE);

        String pauseReason = "Seller suspended";
        Instant now = clock.instant();

        for (Listing listing : listings) {
            ListingStatus before = listing.getStatus();

            listing.pause(PauseSource.SYSTEM, null, pauseReason, now);

            eventPublisher.publishEvent(new ListingUnpublishedEvent(listing.getId(), UnpublishReason.SELLER_SUSPENDED));
            recordAction(listing, ListingLifecycleActionType.PAUSED, before, listing.getStatus(), LifecycleActorType.SYSTEM, null, pauseReason, now);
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
}
