package com.wick66d.gamix_spring.ledger;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerPosting {
    @Id
    @GeneratedValue
    private UUID id;
    @Enumerated(EnumType.STRING)
    private PostingType type;
    private UUID orderId;
    private Instant occurredAt;


    public LedgerPosting(PostingType type, UUID orderId, Instant occurredAt) {
        this.type = type;
        this.orderId = orderId;
        this.occurredAt = occurredAt;
    }
}
