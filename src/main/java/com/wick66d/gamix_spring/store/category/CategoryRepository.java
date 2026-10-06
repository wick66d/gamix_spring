package com.wick66d.gamix_spring.store.category;

import com.wick66d.gamix_spring.store.category.entities.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByIdAndProduct_Id(Long categoryId, Long productId);

    boolean existsByNameAndProduct_Id(String name, Long productId);
    boolean existsByNameAndProduct_IdAndIdNot(String name, Long productId, Long platformId);

}
