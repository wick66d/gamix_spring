package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.UnauthorizedException;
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

    private UUID reservationId;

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
    private Instant paidAt;
    private Instant deliveredAt;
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

    public void markPaymentCaptured(Instant capturedAt){
        if(orderStatus != OrderStatus.PENDING_PAYMENT || paymentStatus != PaymentStatus.PROCESSING){
            throw new IllegalStateException("Order is not awaiting payment");
        }

        paymentStatus = PaymentStatus.CAPTURED;
        orderStatus = OrderStatus.CONFIRMED;
        fulfillmentStatus = FulfillmentState.AWAITING_SELLER;
        paidAt = capturedAt;


    }

    public void markPaymentFailed(){
        if(orderStatus != OrderStatus.PENDING_PAYMENT || paymentStatus != PaymentStatus.PROCESSING){
            throw new IllegalStateException("Order is not awaiting a payment result");
        }

        paymentStatus = PaymentStatus.FAILED;
    }

    public void beginPayment(UUID authenticatedBuyerId, Instant now){
        if(!buyerId.equals(authenticatedBuyerId)){
            throw new UnauthorizedException("This order belongs to a different buyer");
        }

        if(orderStatus != OrderStatus.PENDING_PAYMENT){
            throw new IllegalStateException("Order is not awaiting payment");
        }

        if(!expiresAt.isAfter(now)){
            throw new IllegalStateException("Order has expired");
        }

        if(paymentStatus != PaymentStatus.NOT_STARTED && paymentStatus != PaymentStatus.FAILED){
            throw new IllegalStateException("A payment is already processing");
        }

        paymentStatus = PaymentStatus.PROCESSING;
    }

    public void startFulfillment(){
        if(paymentStatus == PaymentStatus.CAPTURED && orderStatus == OrderStatus.CONFIRMED
                && fulfillmentStatus == FulfillmentState.AWAITING_SELLER){
            orderStatus = OrderStatus.IN_FULFILLMENT;
            fulfillmentStatus = FulfillmentState.IN_PROGRESS;
        } else throw new IllegalStateException("Only confirmed orders can be fulfilled");
    }

    public void deliver(Instant deliveredAt){
        if(orderStatus == OrderStatus.IN_FULFILLMENT
                && fulfillmentStatus == FulfillmentState.IN_PROGRESS){
            orderStatus = OrderStatus.DELIVERED;
            fulfillmentStatus = FulfillmentState.DELIVERED;
            this.deliveredAt = deliveredAt;
        } else throw new IllegalStateException("Only confirmed orders can be fulfilled");
    }


    public void complete(Instant completedAt){
        if(orderStatus != OrderStatus.DELIVERED || fulfillmentStatus != FulfillmentState.DELIVERED){
            throw new IllegalStateException("Only a delivered order can be completed");
        }

        orderStatus = OrderStatus.COMPLETED;
        fulfillmentStatus = FulfillmentState.ACCEPTED;
        this.completedAt = completedAt;
    }


}


