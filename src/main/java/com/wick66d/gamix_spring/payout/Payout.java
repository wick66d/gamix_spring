package com.wick66d.gamix_spring.payout;

import com.wick66d.gamix_spring.exception.InvalidPayoutTransitionException;
import com.wick66d.gamix_spring.exception.PayoutNotAllowedException;
import com.wick66d.gamix_spring.shared.Currency;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
public class Payout {
    @Id
    @GeneratedValue
    private UUID id;
    @Enumerated(EnumType.STRING)
    private PayoutStatus status;
    private UUID sellerId;

    @Column(nullable = false)
    private String provider;
    private String providerPayoutId;

    @Enumerated(EnumType.STRING)
    private Currency currency;
    private BigDecimal amount;

    @Column(
            name = "idempotency_key",
            nullable = false,
            unique = true
    )
    private UUID idempotencyKey;
    @Version
    private Long version;

    private Instant createdAt;
    private Instant startedProcessingAt;
    private Instant completedAt;
    private Instant failedAt;

    private String failureReason;


    public Payout(BigDecimal amount, UUID sellerId, Currency currency, String provider, UUID idempotencyKey, Instant now) {
        this.status = PayoutStatus.REQUESTED;
        if (amount != null && amount.signum() > 0) {
            this.amount = amount;
        } else throw new PayoutNotAllowedException("Requested amount is not available to pay out");
        if (currency != null && currency == Currency.DEFAULT) {
            this.currency = currency;
        } else throw new PayoutNotAllowedException("Currency must be set to EUR");
        this.sellerId = sellerId;
        this.provider = provider;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = now;
    }

    protected Payout() {
    }

    public void startProcessing(String providerPayoutId, Instant now) {
        if (status != PayoutStatus.REQUESTED) {
            throw new InvalidPayoutTransitionException("Payout has already started");
        }

        this.providerPayoutId = providerPayoutId;
        this.status = PayoutStatus.IN_PROGRESS;
        this.startedProcessingAt = now;
    }

    public void markCompleted(Instant now) {
        if (status == PayoutStatus.COMPLETED) {
            return;
        }

        if (status != PayoutStatus.IN_PROGRESS) {
            throw new InvalidPayoutTransitionException("Only a processing payout can be captured");
        }

        this.status = PayoutStatus.COMPLETED;
        this.completedAt = now;
    }

    public void markFailed(String failureReason, Instant now) {
        if (status == PayoutStatus.FAILED) {
            return;
        }

        if (status != PayoutStatus.IN_PROGRESS) {
            throw new InvalidPayoutTransitionException("Only a processing payout can fail");
        }

        this.status = PayoutStatus.FAILED;
        this.failureReason = failureReason;
        this.failedAt = now;
    }
}
