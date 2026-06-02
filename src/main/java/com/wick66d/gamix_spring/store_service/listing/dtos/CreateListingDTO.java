package com.wick66d.gamix_spring.store_service.listing.dtos;

import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.global_enums.ListingType;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateListingDTO(Long categoryId, Long productId, String title, String description,
                               BigDecimal price, int quantityInStock, Long platformId, Long regionId,
                               ListingType listingType, MarketType marketType, List<String> digitalKeys)
{

}
