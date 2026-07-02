package com.wick66d.gamix_spring.search_service.searchListing;

import com.wick66d.gamix_spring.global_enums.MarketType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;
@Repository
public interface SearchListingRepository extends JpaRepository<SearchListing, Long> {
    Page<SearchListing> getSearchListingsByMarketTypeAndProductIdAndCategoryId(MarketType marketType, Long productId, Long categoryId, Pageable pageable);
    Page<SearchListing> getSearchListingsByMarketType(MarketType marketType, Pageable pageable);
    SearchListing getSearchListingById(Long id);
}
