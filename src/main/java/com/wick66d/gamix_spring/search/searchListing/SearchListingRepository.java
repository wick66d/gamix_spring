package com.wick66d.gamix_spring.search.searchListing;

import com.wick66d.gamix_spring.store.InventoryStatus;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.MarketType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SearchListingRepository extends JpaRepository<SearchListing, Long> {
    @Query("""
                select l from SearchListing l
                where l.marketType = :marketType
                and l.productId = :productId
                and l.categoryId = :categoryId
                and l.inventoryStatus = InventoryStatus.AVAILABLE
                and l.status = ListingStatus.ACTIVE
                and (:regions is null or l.regionId in :regions)
                and (:platforms is null or l.platformId in :platforms)
                and (cast(:searchTerm as string) is null or lower(l.title) like concat('%', cast(:searchTerm as string), '%'))
            """)
    Page<SearchListing> findSearchListings(@Param("marketType") MarketType marketType,
                                           @Param("productId") Long productId,
                                           @Param("categoryId") Long categoryId,
                                           @Param("regions") List<Long> regions,
                                           @Param("platforms") List<Long> platforms,
                                           @Param("searchTerm") String searchTerm,
                                           Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
             update SearchListing listing
             set listing.productName = :name,
                 listing.marketType = :marketType
            where listing.productId = :productId
            """)
    void updateProductCopy(
            @Param("productId") Long productId,
            @Param("name") String name,
            @Param("marketType") MarketType marketType
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
             update SearchListing listing
             set listing.categoryName = :name
            where listing.categoryId = :categoryId
            """)
    void updateCategoryCopy(
            @Param("categoryId") Long categoryId,
            @Param("name") String name
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
             update SearchListing listing
             set listing.platformName = :name
            where listing.platformId = :platformId
            """)
    void updatePlatformName(
            @Param("platformId") Long platformId,
            @Param("name") String name
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
             update SearchListing listing
             set listing.regionName = :name
            where listing.regionId = :regionId
            """)
    void updateRegionName(
            @Param("regionId") Long regionId,
            @Param("name") String name
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
             update SearchListing listing
             set listing.sellerName = :name
            where listing.sellerId = :sellerId
            """)
    void updateSellerName(
            @Param("sellerId") UUID sellerId,
            @Param("name") String name
    );

    List<SearchListing> findTop5BySellerIdAndIdNotAndInventoryStatusAndStatus(UUID sellerId, Long currentListingId, InventoryStatus inventoryStatus, ListingStatus status);
}
