package com.wick66d.gamix_spring.store_service.listing.entities;

import com.wick66d.gamix_spring.global_enums.ListingType;
import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.identity_service.entities.User;
import com.wick66d.gamix_spring.store_service.category.entities.Category;
import com.wick66d.gamix_spring.store_service.platform.Platform;
import com.wick66d.gamix_spring.store_service.product.entities.Product;
import com.wick66d.gamix_spring.store_service.region.Region;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
@Getter
@Setter
@Entity
public class Listing {
    @Id
    @GeneratedValue
    private Long id;

    private String title;
    private String description;
    private BigDecimal price;
    private int quantityInStock;

    @Enumerated(EnumType.STRING)
    private ListingType listingType;

    @Enumerated(EnumType.STRING)
    private MarketType marketType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id")
    private User seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "platform_id")
    private Platform platform;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

}
