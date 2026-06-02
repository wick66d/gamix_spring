package com.wick66d.gamix_spring.store_service.platform;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;
@Repository
public interface PlatformRepository extends JpaRepository<Platform, Long> {
}
