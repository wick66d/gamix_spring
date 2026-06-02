package com.wick66d.gamix_spring.search_service.searchListing;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;
@Repository
public interface SearchListingRepository extends JpaRepository<SearchListing, Long> {
    Page<SearchListing> getSearchListingsByCategoryId(Long categoryId, Pageable pageable);

    SearchListing getSearchListingById(Long id);
}
