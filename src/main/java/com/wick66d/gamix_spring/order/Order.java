package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.ListingType;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<OrderStatusChange> statusHistory = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Currency currency;

    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;


    private BigDecimal buyerFee;
    private BigDecimal buyerPercentageRate;
    private BigDecimal buyerFixedRate;
    private BigDecimal commission;
    private BigDecimal sellerNet;
    private BigDecimal sellerPercentageRate;
    private BigDecimal sellerFixedRate;

    private BigDecimal totalAmount;

    @Version
    private Long version;

    private Instant createdAt;
    private Instant expiresAt;
    private Instant paidAt;
    private Instant deliveredAt;
    private Instant completedAt;
    private Instant autoCompleteAt;
    private Instant firstRevealedAt;
    private Instant disputedAt;
    private Instant refundStartedAt;
    private Instant refundedAt;
    private Instant resolvedDisputeAt;

    public List<OrderStatusChange> getStatusHistory() {
        return List.copyOf(statusHistory);
    }

    protected Order() {
    }

    public static Order createPendingOrder(PendingOrderDetails orderDetails, ListingOrderItemSnapshot snapshot, FeePolicy feePolicy, Long quantity) {
        if (orderDetails != null && snapshot != null) {
            Order order = new Order();

            if (orderDetails.buyerId() == null || orderDetails.reservationId() == null ||
                    orderDetails.createdAt() == null || orderDetails.expiresAt() == null) {
                throw new InvalidOrderDetailsException("Missing required details");
            }

            if (snapshot.id() == null || snapshot.sellerId() == null || snapshot.unitPrice() == null || snapshot.listingType() == null) {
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

            if (orderDetails.createdAt().compareTo(orderDetails.expiresAt()) > 0) {
                throw new InvalidOrderDetailsException("Incorrect time captures");
            }

            order.buyerId = orderDetails.buyerId();
            order.reservationId = orderDetails.reservationId();

            order.orderStatus = OrderStatus.PENDING_PAYMENT;

            order.orderItem = new OrderItem(order, snapshot, quantity);

            FeeQuote quote = feePolicy.calculateFeeDetails(quantity, snapshot.categoryType(),
                    order.getOrderItem().getLineTotal(), PaymentMethod.EXTERNAL, snapshot.currency());

            order.currency = snapshot.currency();
            order.buyerFee = quote.buyerFee();
            order.buyerPercentageRate = quote.buyerRates().percentageRate();
            order.buyerFixedRate = quote.buyerRates().fixedRate();
            order.commission = quote.commission();
            order.sellerNet = quote.sellerNet();
            order.sellerPercentageRate = quote.sellerRates().percentageRate();
            order.sellerFixedRate = quote.sellerRates().fixedRate();
            order.totalAmount = quote.totalAmount();

            order.createdAt = orderDetails.createdAt();
            order.expiresAt = orderDetails.expiresAt();

            order.statusHistory.add(new OrderStatusChange(order, null, order.orderStatus, OrderActorType.BUYER, orderDetails.buyerId(),
                    null, orderDetails.createdAt()));

            return order;
        } else {
            throw new InvalidOrderDetailsException("Missing required information");
        }
    }

    public void beginPayment(UUID authenticatedBuyerId, PaymentMethod paymentMethod, FeePolicy feePolicy, Instant now) {
        if (!buyerId.equals(authenticatedBuyerId)) {
            throw new UnauthorizedException("This order belongs to a different buyer");
        }

        if (orderStatus != OrderStatus.PENDING_PAYMENT) {
            throw new InvalidOrderTransitionException("Order is not awaiting payment");
        }

        if (!expiresAt.isAfter(now)) {
            throw new InvalidOrderTransitionException("Order has expired");
        }

        FeeQuote quote = feePolicy.calculateFeeDetails(orderItem.getQuantity(),
                orderItem.getCategoryTypeSnapshot(), orderItem.getLineTotal(), paymentMethod, currency);

        this.paymentMethod = paymentMethod;
        this.buyerFee = quote.buyerFee();
        this.buyerPercentageRate = quote.buyerRates().percentageRate();
        this.buyerFixedRate = quote.buyerRates().fixedRate();
        this.totalAmount = quote.totalAmount();

        OrderStatus before = orderStatus;

        orderStatus = OrderStatus.PROCESSING_PAYMENT;

        statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.BUYER, buyerId,
                null, now));
    }

    public void markExpired(Instant now) {
        if (!canExpireAt(now)) {
            throw new InvalidOrderTransitionException("Order cannot be expired");
        }

        OrderStatus before = orderStatus;

        orderStatus = OrderStatus.EXPIRED;

        statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SYSTEM, null,
                "Payment deadline passed", now));
    }


    public void markPaid(Instant capturedAt) {
        if (orderStatus != OrderStatus.PROCESSING_PAYMENT) {
            throw new InvalidOrderTransitionException("Order is not awaiting payment");
        }

        OrderStatus before = orderStatus;

        orderStatus = OrderStatus.CONFIRMED;
        paidAt = capturedAt;

        statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SYSTEM, null,
                "Payment processed, order confirmed", paidAt));
    }

    public void markPaymentFailed(Instant now) {
        if (orderStatus != OrderStatus.PROCESSING_PAYMENT) {
            throw new InvalidOrderTransitionException("Order is not awaiting a payment result");
        }

        OrderStatus before = orderStatus;

        orderStatus = OrderStatus.PENDING_PAYMENT;

        statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SYSTEM, null,
                "Payment failed, order returned to pending payment", now));
    }

    public void cancelByBuyer(UUID buyerId, Instant now) {
        if (this.buyerId.equals(buyerId) && orderStatus == OrderStatus.PENDING_PAYMENT) {

            OrderStatus before = orderStatus;

            orderStatus = OrderStatus.CANCELLED;

            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.BUYER, buyerId,
                    null, now));
        } else throw new InvalidOrderTransitionException("Invalid cancellation");
    }

    public void cancelBySystem(String reason, Instant now) {
        if (orderStatus == OrderStatus.PENDING_PAYMENT) {
            OrderStatus before = orderStatus;

            orderStatus = OrderStatus.CANCELLED;

            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SYSTEM, null,
                    reason, now));
        } else throw new InvalidOrderTransitionException("Invalid cancellation");
    }

    public void startFulfillment(UUID sellerId, Instant now) {
        if (!orderItem.getSellerId().equals(sellerId)) {
            throw new UnauthorizedException("Invalid seller");
        }
        if (orderStatus == OrderStatus.CONFIRMED) {
            OrderStatus before = orderStatus;

            orderStatus = OrderStatus.IN_FULFILLMENT;

            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SELLER, sellerId,
                    null, now));
        } else throw new InvalidOrderTransitionException("Only confirmed orders can be fulfilled");
    }

    public void deliver(UUID sellerId, Instant deliveredAt, Instant autoCompleteAt) {
        if (!orderItem.getSellerId().equals(sellerId)) {
            throw new UnauthorizedException("Invalid seller");
        }
        if (autoCompleteAt == null || autoCompleteAt.isBefore(deliveredAt)) {
            throw new InvalidOrderDetailsException("Auto-complete deadline must not be before delivery");
        }

        if (orderStatus == OrderStatus.IN_FULFILLMENT) {
            OrderStatus before = orderStatus;

            orderStatus = OrderStatus.DELIVERED;
            this.deliveredAt = deliveredAt;
            this.autoCompleteAt = autoCompleteAt;

            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SELLER, sellerId,
                    null, deliveredAt));
        } else throw new InvalidOrderTransitionException("Only in-fulfillment orders can be delivered");
    }

    public void deliverAutomatically(Instant now, Instant autoCompleteAt) {
        if (orderItem.getListingTypeSnapshot() != ListingType.AUTODELIVERY) {
            throw new InvalidOrderTransitionException("Only auto-delivery types can be auto-delivered");
        }
        if (autoCompleteAt == null || autoCompleteAt.isBefore(now)) {
            throw new InvalidOrderDetailsException("Auto-complete deadline must not be before delivery");
        }

        if (orderStatus == OrderStatus.CONFIRMED) {
            OrderStatus before = orderStatus;

            orderStatus = OrderStatus.DELIVERED;
            this.deliveredAt = now;
            this.autoCompleteAt = autoCompleteAt;

            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SYSTEM, null,
                    "Automatically delivered after auto-complete time has expired", deliveredAt));
        } else throw new InvalidOrderTransitionException("Only confirmed orders can be auto-delivered");
    }


    public void completeByBuyer(UUID buyerId, Instant completedAt) {
        if (!this.buyerId.equals(buyerId)) {
            throw new UnauthorizedException("Unauthorized buyer");
        }

        if (orderStatus != OrderStatus.DELIVERED) {
            throw new InvalidOrderTransitionException("Only a delivered order can be completed");
        }

        OrderStatus before = orderStatus;

        orderStatus = OrderStatus.COMPLETED;
        this.completedAt = completedAt;

        statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.BUYER, buyerId,
                null, completedAt));
    }

    public void autoComplete(Instant now) {
        if (!canAutoCompleteAt(now)) {
            throw new InvalidOrderTransitionException("Order cannot be auto-completed yet");
        }

        OrderStatus before = this.orderStatus;

        orderStatus = OrderStatus.COMPLETED;
        completedAt = now;

        statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SYSTEM,
                null, "Buyer did not confirm before the deadline", now));
    }

    public void recordFirstReveal(Instant now) {
        if (firstRevealedAt == null) {
            this.firstRevealedAt = now;
        }
    }

    //disputes
    public void openDispute(UUID buyerId, UUID orderId, Instant now) {
        if (this.buyerId.equals(buyerId) && orderStatus == OrderStatus.DELIVERED ||
                this.buyerId.equals(buyerId) &&
                        orderStatus == OrderStatus.COMPLETED) {
            orderStatus = OrderStatus.DISPUTED;
            disputedAt = now;
            autoCompleteAt = null;
        } else throw new InvalidOrderTransitionException("Order cannot be disputed.");
    }

    public void resolveDisputeForSeller(Instant now) {
        if (orderStatus == OrderStatus.REFUNDED) {
            orderStatus = OrderStatus.COMPLETED;
            resolvedDisputeAt = now;
        } else throw new InvalidOrderTransitionException("Order cannot be started to refund");
    }

    public void startRefund(Instant now) {
        if (orderStatus == OrderStatus.DISPUTED || orderStatus == OrderStatus.COMPLETED) {
            orderStatus = OrderStatus.REFUND_PENDING;
            refundStartedAt = now;
        } else throw new InvalidOrderTransitionException("Order cannot be started to refund");
    }

    public void markRefund(Instant now) {
        if (orderStatus == OrderStatus.REFUND_PENDING) {
            orderStatus = OrderStatus.REFUNDED;
            refundedAt = now;
        } else throw new InvalidOrderTransitionException("Order cannot be refunded(status not REFUND_PENDING).");
    }

    public boolean canAutoCompleteAt(Instant now) {
        return orderStatus == OrderStatus.DELIVERED &&
                autoCompleteAt != null && !autoCompleteAt.isAfter(now);
    }

    public boolean wasCompleted(Instant now) {
        return this.getCompletedAt().isAfter(now);
    }

    public boolean canExpireAt(Instant now) {
        return orderStatus == OrderStatus.PENDING_PAYMENT &&
                !expiresAt.isAfter(now);
    }


}