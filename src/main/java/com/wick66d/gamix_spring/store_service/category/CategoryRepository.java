package com.wick66d.gamix_spring.store_service.category;

import com.wick66d.gamix_spring.store_service.category.entities.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
}
