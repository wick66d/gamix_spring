package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.InvalidPaymentTransitionException;
import com.wick66d.gamix_spring.shared.Currency;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_idempotency_key",
                        columnNames = "idempotency_key"
                ),
                @UniqueConstraint(
                        name = "uk_payment_provider_reference",
                        columnNames = {"provider", "provider_payment_id"}
                )
        }
)
@Getter
public class Payment {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(nullable = false)
    private UUID orderId;
    @Column(nullable = false)
    private UUID buyerId;
    @Column(nullable = false)
    private String provider; //Mock, Stripe, Adyen, PayPal
    private String providerPaymentId; //id assigned by external provider
    private String checkoutUrl;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;
    @Column(nullable = false)
    private BigDecimal amount; //copied from order
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Currency currency; //copied from order
    @Column(
            name = "idempotency_key",
            nullable = false,
            unique = true
    )
    private UUID idempotencyKey; // if doubleclicked the single generated key will decide to redirect back to the payment rather than creating two payments
    @Version
    private Long version; //This applies optimistic locking to the payment.
    // If two provider callbacks try to update the same payment simultaneously, Hibernate detects that one request updated an old version rather than silently overwriting the newer state.
    private Instant createdAt;
    private Instant expiresAt;
    private Instant refundedAt;
    private Instant completedAt;

    public Payment(UUID orderId, UUID buyerId,
                   String provider, BigDecimal amount, Currency currency, UUID idempotencyKey, Instant now
    ) {
        this.orderId = orderId;
        this.buyerId = buyerId;
        this.provider = provider;
        this.status = PaymentStatus.NOT_STARTED;
        this.amount = amount;
        this.currency = currency;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = now;
    }

    protected Payment() {

    }


    public void startProcessing(String providerPaymentId, String checkoutUrl, Instant expiresAt) {
        if (status != PaymentStatus.NOT_STARTED) {
            throw new InvalidPaymentTransitionException("Payment has already started");
        }

        this.providerPaymentId = providerPaymentId;
        this.checkoutUrl = checkoutUrl;
        this.status = PaymentStatus.PROCESSING;
        this.expiresAt = expiresAt;
    }

    public void markCaptured(Instant capturedAt) {
        if (status == PaymentStatus.CAPTURED) {
            return;
        }

        if (status != PaymentStatus.PROCESSING) {
            throw new InvalidPaymentTransitionException("Only a processing payment can be captured");
        }

        this.status = PaymentStatus.CAPTURED;
        this.completedAt = capturedAt;
    }

    public void markCapturedImmediately(String providerPaymentId, Instant capturedAt) {
        if (status != PaymentStatus.NOT_STARTED) {
            throw new InvalidPaymentTransitionException("Only a not started payment can be captured immediately");
        }

        this.providerPaymentId = providerPaymentId;
        this.status = PaymentStatus.CAPTURED;
        this.completedAt = capturedAt;
    }


    public void markFailed(Instant failedAt) {
        if (status == PaymentStatus.FAILED) {
            return;
        }

        if (status != PaymentStatus.PROCESSING) {
            throw new InvalidPaymentTransitionException("Only a processing payment can fail");
        }

        this.status = PaymentStatus.FAILED;
        this.completedAt = failedAt;
    }

    public void markRefunded(Instant refundedAt) {
        if (status == PaymentStatus.REFUNDED) {
            return;
        }

        if (status != PaymentStatus.CAPTURED) {
            throw new InvalidPaymentTransitionException("Only a captured payment can refund");
        }

        this.status = PaymentStatus.REFUNDED;
        this.refundedAt = refundedAt;
    }

    public boolean canExpireAt(Instant now) {
        return status == PaymentStatus.PROCESSING && expiresAt != null &&
                !expiresAt.isAfter(now);
    }
}
