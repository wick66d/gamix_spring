package com.wick66d.gamix_spring.ledger;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LedgerPostingRepository extends JpaRepository<LedgerPosting, UUID> {
    Optional<LedgerPosting> findByTypeAndReferenceId(PostingType type, UUID referenceId);

    long countByReferenceId(UUID referenceId);

    boolean existsByTypeAndReferenceId(PostingType type, UUID referenceId);
}
