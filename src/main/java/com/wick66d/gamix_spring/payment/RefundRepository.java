package com.wick66d.gamix_spring.payment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefundRepository extends JpaRepository<Refund, UUID> {
    Optional<Refund> findByIdempotencyKey(UUID idempotencyKey);

    Optional<Refund> findByProviderRefundIdAndProvider(String providerRefundId, String provider);

    List<Refund> findByOrderIdOrderByCreatedAtDesc(UUID orderId);

    Optional<Refund> findFirstByOrderIdOrderByCreatedAtDesc(UUID orderId);

    //    orders whose latest attempt has this status, a FAILED one means the buyer is still waiting for the money
    @Query("""
            select r from Refund r
            where r.status = :status
            and not exists (select newer.id from Refund newer
                            where newer.orderId = r.orderId and newer.createdAt > r.createdAt)
            order by r.createdAt
            """)
    Page<Refund> findLatestByStatus(@Param("status") RefundStatus status, Pageable pageable);
}
