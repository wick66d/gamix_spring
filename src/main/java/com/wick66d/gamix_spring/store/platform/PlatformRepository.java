package com.wick66d.gamix_spring.store.platform;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlatformRepository extends JpaRepository<Platform, Long> {
    // Used only so MapStruct can access and map out to PlatformSnapshotDTO to send to searchService
    // for map to SearchPlatform
    @EntityGraph(attributePaths = "product") //when loading platforms, also load product.
    List<Platform> findAll();

    boolean existsPlatformByName(String name);
}
