package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.global_enums.Currency;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
public class Order {
    @Id
    @GeneratedValue
    private UUID id;
    private UUID buyerId;
    @Enumerated(EnumType.STRING)
    private OrderStatus orderStatus;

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
    private BigDecimal platformFeeAmount;
    private BigDecimal totalAmount;

    @Version
    private Long version;

    private Instant createdAt;
    private Instant expiresAt;
    private Instant paidAt;
    private Instant deliveredAt;
    private Instant completedAt;

    protected Order() {
    }

    public static Order createPendingOrder(PendingOrderDetails orderDetails, ListingOrderItemSnapshot snapshot, Long quantity) {
        if (orderDetails != null && snapshot != null) {
            Order order = new Order();

            if (orderDetails.buyerId() == null || orderDetails.reservationId() == null ||
                    orderDetails.createdAt() == null || orderDetails.expiresAt() == null || orderDetails.platformFeeAmount() == null) {
                throw new InvalidOrderDetailsException("Missing required details");
            }

            if (snapshot.id() == null || snapshot.sellerId() == null || snapshot.unitPrice() == null) {
                throw new InvalidListingDetailsException("Missing required information from listing");
            }

            if (quantity == null || quantity < 1) {
                throw new InvalidOrderDetailsException("Unsupported quantity");
            }

            if (orderDetails.buyerId().equals(snapshot.sellerId())) {
                throw new SelfPurchaseNotAllowedException("Purchasing own listing is not allowed");
            }

            if (snapshot.unitPrice().compareTo(BigDecimal.valueOf(0)) < 0) {
                throw new InvalidListingDetailsException("Unsupported price");
            }

            if (orderDetails.platformFeeAmount().compareTo(BigDecimal.valueOf(0)) < 0) {
                throw new InvalidListingDetailsException("Unsupported price");
            }

            if (orderDetails.createdAt().compareTo(orderDetails.expiresAt()) > 0) {
                throw new InvalidOrderDetailsException("Incorrect time captures");
            }

            order.buyerId = orderDetails.buyerId();
            order.reservationId = orderDetails.reservationId();

            order.orderStatus = OrderStatus.PENDING_PAYMENT;

            order.orderItem = new OrderItem(order, snapshot, quantity);

            order.currency = Currency.EUR;
            order.platformFeeAmount = orderDetails.platformFeeAmount();
            order.totalAmount = order.orderItem.getLineTotal().add(orderDetails.platformFeeAmount());

            order.createdAt = orderDetails.createdAt();
            order.expiresAt = orderDetails.expiresAt();

            return order;
        } else {
            throw new InvalidOrderDetailsException("Missing required information");
        }
    }

    public void beginPayment(UUID authenticatedBuyerId, Instant now) {
        if (!buyerId.equals(authenticatedBuyerId)) {
            throw new UnauthorizedException("This order belongs to a different buyer");
        }

        if (orderStatus != OrderStatus.PENDING_PAYMENT) {
            throw new InvalidOrderTransitionException("Order is not awaiting payment");
        }

        if (!expiresAt.isAfter(now)) {
            throw new InvalidOrderTransitionException("Order has expired");
        }

        orderStatus = OrderStatus.PROCESSING_PAYMENT;
    }

    public void markExpired(Instant now) {
        if (!canExpireAt(now)) {
            throw new InvalidOrderTransitionException("Order cannot be expired");
        }

        orderStatus = OrderStatus.EXPIRED;
    }


    public void markPaid(Instant capturedAt) {
        if (orderStatus != OrderStatus.PROCESSING_PAYMENT) {
            throw new InvalidOrderTransitionException("Order is not awaiting payment");
        }

        orderStatus = OrderStatus.CONFIRMED;
        paidAt = capturedAt;
    }

    public void markPaymentFailed() {
        if (orderStatus != OrderStatus.PROCESSING_PAYMENT) {
            throw new InvalidOrderTransitionException("Order is not awaiting a payment result");
        }

        orderStatus = OrderStatus.PENDING_PAYMENT;
    }

    public void cancelByBuyer(UUID buyerId) {
        if (this.buyerId.equals(buyerId) && orderStatus == OrderStatus.PENDING_PAYMENT) {
            orderStatus = OrderStatus.CANCELLED;
        } else throw new InvalidOrderTransitionException("Invalid cancellation");
    }

    public void startFulfillment() {
        if (orderStatus == OrderStatus.CONFIRMED) {
            orderStatus = OrderStatus.IN_FULFILLMENT;
        } else throw new InvalidOrderTransitionException("Only confirmed orders can be fulfilled");
    }

    public void deliver(Instant deliveredAt) {
        if (orderStatus == OrderStatus.IN_FULFILLMENT) {
            orderStatus = OrderStatus.DELIVERED;
            this.deliveredAt = deliveredAt;
        } else throw new InvalidOrderTransitionException("Only confirmed orders can be delivered");
    }


    public void complete(Instant completedAt) {
        if (orderStatus != OrderStatus.DELIVERED) {
            throw new InvalidOrderTransitionException("Only a delivered order can be completed");
        }

        orderStatus = OrderStatus.COMPLETED;
        this.completedAt = completedAt;
    }

    public boolean canExpireAt(Instant now) {
        return orderStatus == OrderStatus.PENDING_PAYMENT &&
                !expiresAt.isAfter(now);
    }
}