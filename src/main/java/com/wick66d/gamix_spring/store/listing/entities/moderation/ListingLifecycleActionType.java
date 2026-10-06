package com.wick66d.gamix_spring.store.listing.entities.moderation;

public enum ListingLifecycleActionType {
    CREATED,
    SUBMITTED_FOR_REVIEW,
    EDITED_REQUIRES_REVIEW,
    EDITED_AFTER_REJECTION,
    EDITED_AFTER_PAUSE,
    APPROVED,
    REJECTED,
    PAUSED,
    RESUMED,
    DELETED
}
