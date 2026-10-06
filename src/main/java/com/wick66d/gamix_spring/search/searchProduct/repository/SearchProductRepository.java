package com.wick66d.gamix_spring.search.searchProduct.repository;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SearchProductRepository extends JpaRepository<SearchProduct, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p
            from SearchProduct p
            where p.id = :id
            """)
    Optional<SearchProduct> findByIdForUpdate(@Param("id") Long id);

    List<SearchProduct> findByMarketType(MarketType marketType);

    SearchProduct findSearchProductByMarketTypeAndId(MarketType marketType, Long id);
}
