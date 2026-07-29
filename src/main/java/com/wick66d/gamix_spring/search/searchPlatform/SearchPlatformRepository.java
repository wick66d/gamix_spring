package com.wick66d.gamix_spring.search.searchPlatform;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SearchPlatformRepository extends JpaRepository<SearchPlatform, Long> {
    List<SearchPlatform> getSearchPlatformByProductId(Long productId);
}
