package com.wick66d.gamix_spring.store.listing.entities;

import com.wick66d.gamix_spring.exception.InvalidPurchaseQuantityException;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.ListingType;
import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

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
    private Long quantityInStock;

    private Integer minimumQuantity;

    @Enumerated(EnumType.STRING)
    private ListingType listingType;

    @Enumerated(EnumType.STRING)
    private MarketType marketType;

    @Enumerated(EnumType.STRING)
    private ListingStatus status;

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

    @Version
    private Long version;

    public void reserveStock(Long quantity){
        if(quantity == null || quantity <= 0){
            throw new InvalidPurchaseQuantityException("Quantity must be positive");
        }

        if(quantity < minimumQuantity || quantity > quantityInStock){
            throw new InvalidPurchaseQuantityException("Requested quantity is unavailable");
        }

        quantityInStock -= quantity;

        if(quantityInStock == 0){
            status = ListingStatus.SOLD;
        }

    }

    public void releaseStock(Long quantity){
        if(quantity == null || quantity <= 0){
            throw new IllegalArgumentException("Released quantity must be positive");
        }

        quantityInStock += quantity;

        if(status == ListingStatus.SOLD){
            status = ListingStatus.ACTIVE;
        }
    }

}
