package com.wick66d.gamix_spring.search.searchPlatform;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SearchPlatformRepository extends JpaRepository<SearchPlatform, Long> {
    @Modifying(flushAutomatically = true)
    @Query("update SearchPlatform p set p.productName = :name where p.productId = :productId")
    void updateProductName(@Param("productId") Long productId, @Param("name") String name);

    void deleteByProductId(Long productId);

    List<SearchPlatform> getSearchPlatformByProductId(Long productId);
}
