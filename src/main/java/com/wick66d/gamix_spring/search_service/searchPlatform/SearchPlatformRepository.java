package com.wick66d.gamix_spring.search_service.searchPlatform;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SearchPlatformRepository extends JpaRepository<SearchPlatform, Long> {
    List<SearchPlatform> getSearchPlatformByProductId(Long productId);
}
