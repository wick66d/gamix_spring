package com.wick66d.gamix_spring.seller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SellerProfileRepository extends JpaRepository<SellerProfile, UUID> {
    @EntityGraph(attributePaths = "user")
    Page<SellerProfile> findByStatusOrderBySubmittedAtDesc(SellerOnboardingStatus status, Pageable pageable);
}
