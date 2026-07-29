package com.wick66d.gamix_spring.search.searchRegion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SearchRegionRepository extends JpaRepository<SearchRegion, Long> {
    List<SearchRegion> getSearchRegionByProductId(Long productId);
}
