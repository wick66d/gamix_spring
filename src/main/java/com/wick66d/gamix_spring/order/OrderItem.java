package com.wick66d.gamix_spring.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Getter
@Setter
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
    private Long platformId;
    private String platformNameSnapshot;
    private Long regionId;
    private String regionNameSnapshot;



    private Long quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;



    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    public OrderItem(Long listingId, String listingTitleSnapshot,
                     UUID sellerId, String sellerNameSnapshot,
                     Long productId, String productNameSnapshot,
                     Long platformId, String platformNameSnapshot,
                     Long regionId, String regionNameSnapshot,
                     Long categoryId, String categoryNameSnapshot,
                     Long quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        this.listingId = listingId;
        this.listingTitleSnapshot = listingTitleSnapshot;

        this.sellerId = sellerId;
        this.sellerNameSnapshot = sellerNameSnapshot;

        this.productId = productId;
        this.productNameSnapshot = productNameSnapshot;
        this.platformId = platformId;
        this.platformNameSnapshot = platformNameSnapshot;
        this.regionId = regionId;
        this.regionNameSnapshot = regionNameSnapshot;
        this.categoryId = categoryId;
        this.categoryNameSnapshot = categoryNameSnapshot;

        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
    }

    public OrderItem() {

    }

//    product metadata snapshot?
}
