package com.wick66d.gamix_spring.store.listing.delivery;

import com.wick66d.gamix_spring.exception.InvalidDeliveryTransitionException;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "delivery_codes")
public class DeliveryCode {
    @Id
    @GeneratedValue
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private Listing listing;
    @Getter
    @Convert(converter = DeliverySecretConverter.class)
    @Column(name = "secret_ciphertext", nullable = false, updatable = false)
    private String secret;
    @Column(nullable = false, updatable = false)
    private String fingerprint;
    @Enumerated(EnumType.STRING)
    private DeliveryCodeStatus status;
    @Column(nullable = false, updatable = false)
    private UUID sellerId;
    private UUID reservationId;
    private Instant createdAt;
    private Instant deliveredAt;
    private Instant removedAt;

    protected DeliveryCode() {
    }

    public static DeliveryCode upload(Listing listing, String secret, String fingerprint, Instant now) {
        DeliveryCode deliveryCode = new DeliveryCode();
        deliveryCode.listing = listing;
        deliveryCode.secret = secret;
        deliveryCode.fingerprint = fingerprint;
        deliveryCode.sellerId = listing.getSeller().getId();
        deliveryCode.status = DeliveryCodeStatus.AVAILABLE;
        deliveryCode.createdAt = now;

        return deliveryCode;
    }

    public void deliverTo(UUID reservationId, Instant now) {
        if (this.status == DeliveryCodeStatus.AVAILABLE) {
            this.reservationId = reservationId;
            deliveredAt = now;
            status = DeliveryCodeStatus.DELIVERED;
        } else throw new InvalidDeliveryTransitionException("An available code can only be delivered");
    }

    public void remove(Instant now) {
        if (this.status == DeliveryCodeStatus.AVAILABLE) {
            status = DeliveryCodeStatus.REMOVED;
            removedAt = now;
        } else throw new InvalidDeliveryTransitionException("An available code can only be removed");
    }

}
