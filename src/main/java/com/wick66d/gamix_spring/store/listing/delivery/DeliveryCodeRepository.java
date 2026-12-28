package com.wick66d.gamix_spring.store.listing.delivery;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeliveryCodeRepository extends JpaRepository<DeliveryCode, UUID> {
    @Query("""
            select new com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeView(d.id, d.status, d.createdAt, d.deliveredAt)
                        from DeliveryCode  d
            where d.listing.id = :listingId
            order by d.createdAt
            """)
    List<DeliveryCodeView> findViewsByListingId(@Param("listingId") Long listingId);

    @Query("""
                select d.fingerprint from DeliveryCode d
                    where d.sellerId = :sellerId
                                and d.status <> :removed
            and d.fingerprint in :fingerprints
            """)
    List<String> findExistingFingerprints(@Param("sellerId") UUID sellerId, @Param("removed") DeliveryCodeStatus removed, @Param("fingerprints") Collection<String> fingerprints);

    Optional<DeliveryCode> findByIdAndListing_Id(UUID codeId, Long listingId);

    List<DeliveryCode> findByListing_IdAndStatusOrderByCreatedAtAsc(Long listingId, DeliveryCodeStatus status, Limit limit);

    List<DeliveryCode> findByReservationIdAndStatusOrderByCreatedAtAsc(UUID reservationId, DeliveryCodeStatus status);

    @Modifying
    @Query("""
                update DeliveryCode d
                set d.status = :removed, d.removedAt = :now
                    where d.listing.id = :listingId and d.status = :available
            """)
    int removeAvailableByListingId(@Param("listingId") Long listingId,
                                   @Param("available") DeliveryCodeStatus available,
                                   @Param("removed") DeliveryCodeStatus removed,
                                   @Param("now") Instant now);

    long countByListing_IdAndStatus(Long listingId, DeliveryCodeStatus status);
}
