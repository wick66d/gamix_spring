package com.wick66d.gamix_spring.store.listing.repositories;

import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ListingRepository extends JpaRepository<Listing, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Listing l where l.id = :id")
    Optional<Listing> findByIdForUpdate(@Param("id") Long id);

    Page<Listing> findAllByStatusOrderBySubmittedAtDesc(ListingStatus status, Pageable pageable);

    Optional<Listing> findByIdAndSeller_Id(Long id, UUID sellerId);

    List<Listing> findAllByStatus(ListingStatus status);

    //    duplicate checker
    boolean existsBySeller_IdAndProduct_IdAndCategory_IdAndPlatform_IdAndRegion_IdAndTitleKeyAndStatusNot(
            UUID sellerId,
            Long productId,
            Long categoryId,
            Long platformId,
            Long regionId,
            String titleKey,
            ListingStatus excludedStatus
    );

    //    duplicate checker for update
    boolean existsBySeller_IdAndProduct_IdAndCategory_IdAndPlatform_IdAndRegion_IdAndTitleKeyAndIdNotAndStatusNot(
            UUID sellerId,
            Long productId,
            Long categoryId,
            Long platformId,
            Long regionId,
            String titleKey,
            Long listingId,
            ListingStatus excludedStatus
    );
}
