package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.InvalidRefundTransitionException;
import com.wick66d.gamix_spring.exception.RefundNotAllowedException;
import com.wick66d.gamix_spring.shared.Currency;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
public class Refund {
    @Id
    @GeneratedValue
    private UUID id;
    @Enumerated(EnumType.STRING)
    private RefundStatus status;
    private UUID orderId;

    @Column(nullable = false)
    private String provider;
    private String providerRefundId;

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

    public Refund(BigDecimal amount, Currency currency, String provider, UUID orderId, UUID idempotencyKey, Instant now) {
        this.status = RefundStatus.REQUESTED;
        if (amount != null && amount.signum() > 0) {
            this.amount = amount;
        } else throw new RefundNotAllowedException("Requested amount is not available to refund");
        if (currency != null && currency == Currency.DEFAULT) {
            this.currency = currency;
        } else throw new RefundNotAllowedException("Currency must be set to EUR");
        this.provider = provider;
        this.orderId = orderId;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = now;
    }

    protected Refund() {
    }

    public void startProcessing(String providerRefundId, Instant now) {
        if (status != RefundStatus.REQUESTED) {
            throw new InvalidRefundTransitionException("Payout has already started");
        }

        this.providerRefundId = providerRefundId;
        this.status = RefundStatus.IN_PROGRESS;
        this.startedProcessingAt = now;
    }

    public void markCompleted(Instant now) {
        if (status == RefundStatus.COMPLETED) {
            return;
        }

        if (status != RefundStatus.IN_PROGRESS) {
            throw new InvalidRefundTransitionException("Only a processing refund can be captured");
        }

        this.status = RefundStatus.COMPLETED;
        this.completedAt = now;
    }

    public void markCompletedImmediately(String providerRefundId, Instant now) {
        if (status != RefundStatus.REQUESTED) {
            throw new InvalidRefundTransitionException("Only a requested refund can be captured immediately");
        }

        this.providerRefundId = providerRefundId;
        this.status = RefundStatus.COMPLETED;
        this.completedAt = now;
    }

    public void markFailed(String failureReason, Instant now) {
        if (status == RefundStatus.FAILED) {
            return;
        }

        if (status != RefundStatus.IN_PROGRESS) {
            throw new InvalidRefundTransitionException("Only a processing refund can fail");
        }

        this.status = RefundStatus.FAILED;
        this.failureReason = failureReason;
        this.failedAt = now;
    }
}
