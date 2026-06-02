package com.wick66d.gamix_spring.search_service.searchRegion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SearchRegionRepository extends JpaRepository<SearchRegion, Long> {
    List<SearchRegion> getSearchRegionByProductId(Long productId);
}
