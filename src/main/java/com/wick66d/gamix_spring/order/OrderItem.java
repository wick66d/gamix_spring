package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.store.CategoryType;
import com.wick66d.gamix_spring.store.ListingType;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Getter
public class OrderItem {
    @Id
    @GeneratedValue
    private UUID id;

    private Long listingId;
    private String listingTitleSnapshot;
    private UUID sellerId;
    private String sellerNameSnapshot;

    //    additional info about listing
    private Long productId;
    private String productNameSnapshot;
    private Long categoryId;
    private String categoryNameSnapshot;
    @Enumerated(EnumType.STRING)
    private CategoryType categoryTypeSnapshot;
    private Long platformId;
    private String platformNameSnapshot;
    private Long regionId;
    private String regionNameSnapshot;
    @Enumerated(EnumType.STRING)
    private ListingType listingTypeSnapshot;

    private Long quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;


    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    OrderItem(Order order, ListingOrderItemSnapshot snapshot, Long quantity) {
        this.listingId = snapshot.id();
        this.listingTitleSnapshot = snapshot.title();

        this.order = order;

        this.sellerId = snapshot.sellerId();
        this.sellerNameSnapshot = snapshot.sellerName();

        this.productId = snapshot.productId();
        this.productNameSnapshot = snapshot.productName();

        this.platformId = snapshot.platformId();
        this.platformNameSnapshot = snapshot.platformName();
        
        this.regionId = snapshot.regionId();
        this.regionNameSnapshot = snapshot.regionName();

        this.categoryId = snapshot.categoryId();
        this.categoryNameSnapshot = snapshot.categoryName();
        this.categoryTypeSnapshot = snapshot.categoryType();

        this.listingTypeSnapshot = snapshot.listingType();

        this.quantity = quantity;
        this.unitPrice = snapshot.unitPrice();
        this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    protected OrderItem() {
    }

//    product metadata snapshot?
}
