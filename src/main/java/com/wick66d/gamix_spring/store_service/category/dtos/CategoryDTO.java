package com.wick66d.gamix_spring.store_service.category.dtos;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import com.wick66d.gamix_spring.store_service.product.entities.Product;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;

import java.util.List;
import java.util.UUID;

public record CategoryDTO(Long id,
        Long productId,
        String productName,
        String name,
        CategoryType categoryType, Product product, List<Listing> listings)
{
}

