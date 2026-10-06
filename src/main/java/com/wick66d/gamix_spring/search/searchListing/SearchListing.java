package com.wick66d.gamix_spring.search.searchListing;

import com.wick66d.gamix_spring.global_enums.InventoryStatus;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.ListingType;
import com.wick66d.gamix_spring.global_enums.MarketType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Getter
@Setter
public class SearchListing {
    @Id
    private Long id;

    private Long productId;
    private String productName;

    private Long categoryId;
    private String categoryName;

    private UUID sellerId;
    private String sellerName;

    private Long platformId;
    private String platformName;

    private Long regionId;
    private String regionName;

    private String title;
    @Column(columnDefinition = "TEXT")
    private String description;

    private BigDecimal price;
    private Long quantityInStock;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ListingStatus status;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private InventoryStatus inventoryStatus;

    @Enumerated(EnumType.STRING)
    private ListingType listingType;


    @Enumerated(EnumType.STRING)
    private MarketType marketType;
}
