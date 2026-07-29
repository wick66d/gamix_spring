package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.store.listing.entities.Listing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ListingRepository extends JpaRepository<Listing, Long> {
    boolean existsByTitle(String title);
}
