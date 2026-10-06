package com.wick66d.gamix_spring.store.platform;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlatformRepository extends JpaRepository<Platform, Long> {
    // Used only so MapStruct can access and map out to PlatformSnapshotDTO to send to searchService
    // for map to SearchPlatform
    @EntityGraph(attributePaths = "product") //when loading platforms, also load product.
    List<Platform> findAll();

    boolean existsByNameAndProduct_Id(String name, Long productId);
    boolean existsByNameAndProduct_IdAndIdNot(String name, Long productId, Long platformId);

    Optional<Platform> findByIdAndProduct_Id(Long platformId, Long productId);

}
