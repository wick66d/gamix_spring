package com.wick66d.gamix_spring.store.region;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegionRepository extends JpaRepository<Region, Long> {
    // Used only so MapStruct can access and map out to regionSnapshotDTO to send to searchService
    // for map to SearchRegion
    @EntityGraph(attributePaths = "product") //when loading regions, also load product.
    List<Region> findAll();

    boolean existsByNameAndProduct_Id(String name, Long productId);
    boolean existsByNameAndProduct_IdAndIdNot(String name, Long productId, Long platformId);
    Optional<Region> findByIdAndProduct_Id(Long regionId, Long productId);

}
