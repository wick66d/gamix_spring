package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.global_enums.Currency;
import com.wick66d.gamix_spring.global_enums.FulfillmentState;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
public class Order {
    @Id
    @GeneratedValue
    private UUID id;
    private UUID buyerId;
    @Enumerated(EnumType.STRING)
    private OrderStatus orderStatus;
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus;
    @Enumerated(EnumType.STRING)
    private FulfillmentState fulfillmentStatus;

    @OneToOne(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            optional = false
    )
    private OrderItem orderItem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Currency currency;
    private BigDecimal subtotalAmount;
    private BigDecimal platformFeeAmount;
    private BigDecimal totalAmount;

    @Version
    private Long version;

    private Instant createdAt;
    private Instant expiresAt;
    private Instant completedAt;

    public void assignItem(OrderItem item){
        this.orderItem = item;
        item.setOrder(this);
    }

    public boolean canExpireAt(Instant now){
        return orderStatus == OrderStatus.PENDING_PAYMENT &&
                paymentStatus != PaymentStatus.CAPTURED &&
                !expiresAt.isAfter(now);
    }

    public void markExpired(Instant now){
        if(!canExpireAt(now)){
            throw new IllegalStateException("Order cannot be expired");
        }

        orderStatus = OrderStatus.EXPIRED;
        fulfillmentStatus = FulfillmentState.CANCELLED;
    }

}


