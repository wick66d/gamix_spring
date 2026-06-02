package com.wick66d.gamix_spring.store_service.listing;

import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;
@Repository
public interface ListingRepository extends JpaRepository<Listing, Long> {
    boolean existsByTitle(String title);
}
