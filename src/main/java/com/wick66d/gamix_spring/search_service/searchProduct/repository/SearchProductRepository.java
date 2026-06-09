package com.wick66d.gamix_spring.search_service.searchProduct.repository;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.search_service.searchProduct.entity.SearchProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SearchProductRepository extends JpaRepository<SearchProduct, Long> {
    List<SearchProduct> findByMarketType(MarketType marketType);
    SearchProduct findSearchProductByMarketTypeAndId(MarketType marketType, Long id);
}
