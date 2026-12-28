package com.wick66d.gamix_spring.payment;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByIdempotencyKey(UUID idempotencyKey);

    Optional<Payment> findByProviderAndProviderPaymentId(String provider, String providerPaymentId);

    Optional<Payment> findByOrderIdAndStatus(UUID orderId, PaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.orderId = :orderId and p.status = :status")
    Optional<Payment> findByOrderIdAndStatusForUpdate(@Param("orderId") UUID orderId, @Param("status") PaymentStatus status);

    boolean existsByOrderIdAndBuyerId(UUID orderId, UUID buyerId);

    List<Payment> findTop100ByStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(PaymentStatus paymentStatus, Instant now);
}
