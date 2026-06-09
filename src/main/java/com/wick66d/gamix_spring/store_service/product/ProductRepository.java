package com.wick66d.gamix_spring.store_service.product;

import com.wick66d.gamix_spring.store_service.product.entities.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    @EntityGraph(attributePaths = "categories")
    List<Product> findAll();
}
