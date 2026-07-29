package com.wick66d.gamix_spring.store.category;

import com.wick66d.gamix_spring.store.category.entities.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
}
