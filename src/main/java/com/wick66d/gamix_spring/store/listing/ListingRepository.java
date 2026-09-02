package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.store.listing.entities.Listing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ListingRepository extends JpaRepository<Listing, Long> {
    Optional<Listing> findByIdAndSeller_Id(Long id, UUID sellerId);
    boolean existsByTitle(String title);
}
