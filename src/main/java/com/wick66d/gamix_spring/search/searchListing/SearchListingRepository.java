package com.wick66d.gamix_spring.search.searchListing;

import com.wick66d.gamix_spring.global_enums.MarketType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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
    and (:regions is null or l.regionId in :regions)
    and (:platforms is null or l.platformId in :platforms)
    and (cast(:searchTerm as string) is null or lower(l.title) like concat('%', cast(:searchTerm as string), '%'))
""")
    Page<SearchListing> findSearchListings(@Param("marketType")MarketType marketType,
                                           @Param("productId") Long productId,
                                           @Param("categoryId") Long categoryId,
                                           @Param("regions") List<Long> regions,
                                           @Param("platforms") List<Long> platforms,
                                           @Param("searchTerm") String searchTerm,
                                           Pageable pageable);
    SearchListing getSearchListingById(Long id);
    List<SearchListing> findTop5BySellerIdAndIdNot(UUID sellerId, Long currentListingId);
}
