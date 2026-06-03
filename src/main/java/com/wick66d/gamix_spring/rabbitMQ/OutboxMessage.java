package com.wick66d.gamix_spring.rabbitMQ;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class OutboxMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String aggregateType; //listing, other type
    private Long aggregateId; //its id
    private String eventType; //ListingCreatedEvent, ListingUpdatedEvent, etc.

    @Column(columnDefinition = "TEXT")
    private String payload; //body of the event

    private Instant createdAt;
    private Instant processedAt;

    private int retryCount;
    private String errorMessage;
}
