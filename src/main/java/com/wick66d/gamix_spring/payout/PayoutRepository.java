package com.wick66d.gamix_spring.payout;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PayoutRepository extends JpaRepository<Payout, UUID> {
    Optional<Payout> findByIdempotencyKey(UUID idempotencyKey);

    Optional<Payout> findByProviderPayoutIdAndProvider(String providerPayoutId, String provider);


}
