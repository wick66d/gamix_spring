package com.wick66d.gamix_spring.store_service.region;

import com.wick66d.gamix_spring.store_service.platform.Platform;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;
@Repository
public interface RegionRepository extends JpaRepository<Region, Long> {
    // Used only so MapStruct can access and map out to regionSnapshotDTO to send to searchService
    // for map to SearchRegion
    @EntityGraph(attributePaths = "product") //when loading regions, also load product.
    List<Region> findAll();

    boolean existsRegionByName(String name);
}
