package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByIdempotencyKey(UUID idempotencyKey);

    Optional<Payment> findByProviderAndProviderPaymentId(String provider, String providerPaymentId);

    Optional<Payment> findByIdAndBuyerId(UUID id, UUID buyerId);

    boolean existsByOrderIdAndStatus(UUID orderId, PaymentStatus status);

    List<Payment> findTop100ByStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(PaymentStatus paymentStatus, Instant now);
}
