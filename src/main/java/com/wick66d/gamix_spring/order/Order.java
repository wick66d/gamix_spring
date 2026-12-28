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

    private Instant acceptBy;
    private Instant deliverBy;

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


    public void markPaid(Instant capturedAt, Instant acceptByDuration) {
        if (orderStatus != OrderStatus.PROCESSING_PAYMENT) {
            throw new InvalidOrderTransitionException("Order is not awaiting payment");
        }

        OrderStatus before = orderStatus;

        orderStatus = OrderStatus.CONFIRMED;
        paidAt = capturedAt;
        acceptBy = acceptByDuration;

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

    public void startFulfillment(UUID sellerId, Instant now, Instant deliverBy) {
        if (!orderItem.getSellerId().equals(sellerId)) {
            throw new UnauthorizedException("Invalid seller");
        }

        if (deliverBy == null || deliverBy.isBefore(now)) {
            throw new InvalidOrderDetailsException("Deliver-by deadline must not be before fulfillment start");
        }

        if (orderStatus == OrderStatus.CONFIRMED && this.acceptBy != null && this.acceptBy.isAfter(now)) {
            OrderStatus before = orderStatus;

            orderStatus = OrderStatus.IN_FULFILLMENT;
            this.acceptBy = null;
            this.deliverBy = deliverBy;
            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SELLER, sellerId,
                    null, now));
        } else throw new InvalidOrderTransitionException("Only confirmed and not expired orders can be fulfilled");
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
            this.deliverBy = null;
            this.deliveredAt = deliveredAt;
            this.autoCompleteAt = autoCompleteAt;

            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SELLER, sellerId,
                    null, deliveredAt));
        } else throw new InvalidOrderTransitionException("Only in-fulfillment can be delivered");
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
            //since a markPaid order sets a 24h timer but
            // if the listingType is auto it skips fulfillment and has to null out acceptby.
            this.acceptBy = null;
            this.autoCompleteAt = autoCompleteAt;

            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SYSTEM, null,
                    "Codes delivered automatically after the payment", deliveredAt));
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
        this.autoCompleteAt = null;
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
        this.autoCompleteAt = null;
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
    public void openDispute(UUID buyerId, Instant now) {
        if (!this.buyerId.equals(buyerId)) {
            throw new InvalidOrderDetailsException("Order cannot be disputed. (id mismatch)");
        }
        //a confirmed order needs no dispute: it is refunded by itself when the seller doesn't start before acceptBy
        if (orderStatus == OrderStatus.DELIVERED || orderStatus == OrderStatus.IN_FULFILLMENT) {
            OrderStatus before = orderStatus;

            orderStatus = OrderStatus.DISPUTED;
            disputedAt = now;
            resolvedDisputeAt = null;
            acceptBy = null;
            deliverBy = null;
            autoCompleteAt = null;

            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.BUYER, buyerId,
                    null, now));
        } else throw new InvalidOrderTransitionException("Only a started or delivered order can be disputed");
    }

    public void startRefund(RefundDecision decision, Instant now) {
        if (decision == null) throw new InvalidOrderDetailsException("Refund decision is required");

        if (orderStatus != decision.from()) {
            throw new InvalidOrderTransitionException("Order cannot be refunded from status " + orderStatus);
        }

        //a confirmed order is only refunded after the seller's window to start it is over
        if (orderStatus == OrderStatus.CONFIRMED && (acceptBy == null || acceptBy.isAfter(now))) {
            throw new InvalidOrderTransitionException("The seller can still start this order");
        }

        OrderStatus before = orderStatus;

        orderStatus = OrderStatus.REFUND_PENDING;
        refundStartedAt = now;
        acceptBy = null;
        if (before == OrderStatus.DISPUTED) {
            resolvedDisputeAt = now;
        }

        statusHistory.add(new OrderStatusChange(this, before, orderStatus, decision.actorType(), decision.actorId(),
                decision.reason(), now));
    }

    public void markRefund(Instant now) {
        if (orderStatus == OrderStatus.REFUND_PENDING) {
            OrderStatus before = orderStatus;

            orderStatus = OrderStatus.REFUNDED;
            refundedAt = now;

            statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.SYSTEM, null,
                    "Money returned to the buyer", now));
        } else throw new InvalidOrderTransitionException("Order cannot be refunded(status not REFUND_PENDING).");
    }

    //a seller is only paid for something they delivered, so winning before that puts them back to work
    public void resolveDisputeForSeller(UUID adminId, String reason, Instant now, Instant newDeliverBy) {
        if (orderStatus != OrderStatus.DISPUTED) {
            throw new InvalidOrderTransitionException("Only a disputed order can be resolved for the seller");
        }

        OrderStatus before = orderStatus;

        if (deliveredAt != null) {
            orderStatus = OrderStatus.COMPLETED;
            completedAt = now;
        } else {
            if (newDeliverBy == null || newDeliverBy.isBefore(now)) {
                throw new InvalidOrderDetailsException("The seller needs a new deadline to deliver");
            }
            orderStatus = OrderStatus.IN_FULFILLMENT;
            deliverBy = newDeliverBy;
        }
        resolvedDisputeAt = now;

        statusHistory.add(new OrderStatusChange(this, before, orderStatus, OrderActorType.ADMIN, adminId,
                reason, now));
    }

    //deliverBy doesn't lock the seller out, it only makes being late a valid reason to dispute
    public boolean isOverdueAt(Instant now) {
        return orderStatus == OrderStatus.IN_FULFILLMENT &&
                deliverBy != null && !deliverBy.isAfter(now);
    }

    public boolean canAutoCompleteAt(Instant now) {
        return orderStatus == OrderStatus.DELIVERED &&
                autoCompleteAt != null && !autoCompleteAt.isAfter(now);
    }

    public boolean wasCompleted() {
        if (this.getCompletedAt() == null) {
            return false;
        } else return true;
    }

    public boolean canExpireAt(Instant now) {
        return orderStatus == OrderStatus.PENDING_PAYMENT &&
                !expiresAt.isAfter(now);
    }


}