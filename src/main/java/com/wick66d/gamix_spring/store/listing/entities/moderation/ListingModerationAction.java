package com.wick66d.gamix_spring.store.listing.entities.moderation;


import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "listing_moderation_actions",
        indexes = {
                @Index(name = "idx_listing_moderation_actions_listing_time",
                        columnList = "listing_id, occurred_at")}
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ListingModerationAction {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private Listing listing;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 50)
    private ListingLifecycleActionType actionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 50)
    private ListingStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 50)
    private ListingStatus toStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_type", nullable = false, length = 20)
    private LifecycleActorType actorType;

    private UUID actorId;

    @Column(length = 1000)
    private String reason;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    private ListingModerationAction(
            Listing listing,
            ListingLifecycleActionType actionType,
            ListingStatus fromStatus,
            ListingStatus toStatus,
            LifecycleActorType actorType,
            UUID actorId,
            String reason,
            Instant occurredAt
    ) {
        this.listing = listing;
        this.actionType = actionType;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.actorType = actorType;
        this.actorId = actorId;
        this.reason = reason;
        this.occurredAt = occurredAt;
    }

    public static ListingModerationAction record(
            Listing listing,
            ListingLifecycleActionType actionType,
            ListingStatus fromStatus,
            ListingStatus toStatus,
            LifecycleActorType actorType,
            UUID actorId,
            String reason,
            Instant occurredAt
    ) {
        return new ListingModerationAction(
                listing,
                actionType,
                fromStatus,
                toStatus,
                actorType,
                actorId,
                reason,
                occurredAt
        );
    }
}
