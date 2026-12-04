package com.wick66d.gamix_spring.ledger;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LedgerPostingRepository extends JpaRepository<LedgerPosting, UUID> {
    Optional<LedgerPosting> findByTypeAndOrderId(PostingType type, UUID orderId);

    long countByOrderId(UUID orderId);

    boolean existsByTypeAndOrderId(PostingType type, UUID orderId);
}
