package com.wick66d.gamix_spring.store_service.seed;

import com.wick66d.gamix_spring.global_enums.ListingType;
import com.wick66d.gamix_spring.global_enums.MarketType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;
@Getter
@Setter
public class ListingSeedDTO {
    private Long id;
    private Long productId;
    private Long categoryId;
    private UUID sellerId;
    private Long platformId;
    private Long regionId;
    private String title;
    private String description;
    private String sellerName;
    private BigDecimal price;
    private int quantityInStock;
    @Enumerated(EnumType.STRING)
    private ListingType listingType;
    @Enumerated(EnumType.STRING)
    private MarketType marketType;

}
