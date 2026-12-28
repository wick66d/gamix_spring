package com.wick66d.gamix_spring.dispute;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface DisputeRepository extends JpaRepository<Dispute, UUID> {
    Optional<Dispute> findByIdAndSellerId(UUID id, UUID sellerId);

    //    only the two people in the order may see its dispute. An order can have more than one, the newest counts
    @Query("""
            select d from Dispute d
            where d.orderId = :orderId and (d.buyerId = :userId or d.sellerId = :userId)
            order by d.createdAt desc
            limit 1
            """)
    Optional<Dispute> findByOrderIdForParticipant(@Param("orderId") UUID orderId, @Param("userId") UUID userId);

    Page<Dispute> findBySellerIdAndStatusOrderByCreatedAtAsc(UUID sellerId, DisputeStatus status, Pageable pageable);

    Page<Dispute> findByStatusOrderByCreatedAtAsc(DisputeStatus status, Pageable pageable);

    List<Dispute> findTop100ByStatusAndSellerResponseDeadlineLessThanEqualOrderBySellerResponseDeadlineAsc(DisputeStatus status, Instant now);
}
