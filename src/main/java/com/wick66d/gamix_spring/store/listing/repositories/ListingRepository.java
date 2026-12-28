package com.wick66d.gamix_spring.store.listing.repositories;

import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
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

    @EntityGraph(attributePaths = {"seller", "product", "category", "platform", "region"})
    Page<Listing> findAllByStatusOrderBySubmittedAtDesc(ListingStatus status, Pageable pageable);

    Optional<Listing> findByIdAndSeller_IdAndStatusNot(Long id, UUID sellerId, ListingStatus status);

    @EntityGraph(attributePaths = {"seller", "product", "category", "platform", "region"})
    Page<Listing> findAllBySeller_IdAndStatusNotOrderByCreatedAtDesc(UUID sellerId, ListingStatus excludedStatus, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select l from Listing l where l.id = :id and l.seller.id = :sellerId
            """)
    Optional<Listing> findByIdAndSellerIdForUpdate(@Param("id") Long id, @Param("sellerId") UUID sellerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select l from Listing l where l.seller.id = :sellerId and l.status = :status
                        order by l.id
            """)
    List<Listing> findAllBySellerIdAndStatusForUpdate(@Param("sellerId") UUID sellerId, @Param("status") ListingStatus status);

    @EntityGraph(attributePaths = {"seller", "product", "category", "platform", "region"})
    List<Listing> findAllByStatus(ListingStatus status);

    boolean existsByIdAndSeller_Id(Long listingId, UUID sellerId);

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
