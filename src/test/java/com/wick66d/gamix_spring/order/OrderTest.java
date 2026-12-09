package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.InvalidOrderTransitionException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.store.listing.ListingFixtures;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.wick66d.gamix_spring.order.OrderFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

public class OrderTest {
    @Test
    void pendingOrderCanExpireAfterDeadline() {
        Order order = pendingOrder();

        assertTrue(order.canExpireAt(EXPIRATION.plusSeconds(1)));
    }

    @Test
    void pendingOrderCannotExpireBeforeDeadline() {
        Order order = pendingOrder();

        assertFalse(order.canExpireAt(EXPIRATION.minusSeconds(5)));
    }

    @Test
    void confirmedOrderCannotExpire() {
        Order order = OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()));

        assertFalse(order.canExpireAt(EXPIRATION.plusSeconds(5)));
    }

    @Test
    void markExpiredChangesOrder() {
        Order order = pendingOrder();

        order.markExpired(EXPIRATION.plusSeconds(1));

        assertEquals(OrderStatus.EXPIRED, order.getOrderStatus());
    }

    @Test
    void pendingOrderCalculatesFeeQuote() {
        Order order = pendingOrder();

        assertNotNull(order.getBuyerFee());
        assertNotNull(order.getCommission());
        assertNotNull(order.getSellerNet());
        assertNotNull(order.getSellerPercentageRate());
        assertNotNull(order.getSellerFixedRate());

    }


    @Test
    void confirmedOrderCanStartFulfillment() {
        Order order = OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));

        assertEquals(OrderStatus.IN_FULFILLMENT, order.getOrderStatus());
    }

    @Test
    void unconfirmedOrderCannotStartFulfillment() {
        Order order = OrderFixtures.processingOrder(pendingOrder());

        assertThrows(InvalidOrderTransitionException.class, () -> order.startFulfillment(ListingFixtures.SELLER_ID, CURRENT));
    }

    @Test
    void inProgressOrderCanBeDelivered() {
        Order order = OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));
        Instant deliveredAt = LATER.plusSeconds(20);

        order.deliver(ListingFixtures.SELLER_ID, deliveredAt, deliveredAt.plus(Duration.ofHours(24)));

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertEquals(deliveredAt, order.getDeliveredAt());
        assertEquals(deliveredAt.plus(Duration.ofHours(24)), order.getAutoCompleteAt());
    }

    @Test
    void notInProgressOrderCannotBeDelivered() {
        Order order = OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()));

        assertThrows(InvalidOrderTransitionException.class, () -> order.deliver(ListingFixtures.SELLER_ID, CURRENT, AUTO_COMPLETE_AT));
    }

    @Test
    void deliveredOrderCanBeCompleted() {
        Order order = OrderFixtures.deliveredOrder(ListingFixtures.SELLER_ID, OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()))));
        Instant completedAt = LATER.plusSeconds(20);

        order.completeByBuyer(BUYER_ID, completedAt);


        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(completedAt, order.getCompletedAt());
    }

    @Test
    void deliveredOrderCannotAutoCompleteBeforeDeadline() {
        Order order = OrderFixtures.deliveredOrder(ListingFixtures.SELLER_ID, OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()))));

        assertThrows(InvalidOrderTransitionException.class, () -> order.autoComplete(AUTO_COMPLETE_AT.minusSeconds(1)));

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertNull(order.getCompletedAt());
    }

    @Test
    void deliveredOrderAutoCompletesExactlyAtDeadline() {
        Order order = OrderFixtures.deliveredOrder(ListingFixtures.SELLER_ID, OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()))));

        order.autoComplete(AUTO_COMPLETE_AT);

        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(AUTO_COMPLETE_AT, order.getCompletedAt());

        OrderStatusChange change = lastChange(order);
        assertEquals(OrderStatus.DELIVERED, change.getFromStatus());
        assertEquals(OrderStatus.COMPLETED, change.getToStatus());
        assertEquals(OrderActorType.SYSTEM, change.getActorType());
        assertNull(change.getActorId());

    }

    @Test
    void otherBuyerCannotCompleteDeliveredOrder() {
        Order order = deliveredOrder(SELLER_ID, inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder()))));
        UUID otherBuyer = UUID.randomUUID();

        assertThrows(UnauthorizedException.class, () -> order.completeByBuyer(otherBuyer, LATER));

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertNull(order.getCompletedAt());
    }

    @Test
    void notDeliveredOrderCannotBeCompleted() {
        Order order = OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));

        assertThrows(InvalidOrderTransitionException.class, () -> order.completeByBuyer(BUYER_ID, LATER.plusSeconds(500)));
    }

    private static OrderStatusChange lastChange(Order order) {
        List<OrderStatusChange> history = order.getStatusHistory();
        return history.getLast();
    }

    @Test
    void newOrderStartsItsHistory() {
        Order order = pendingOrder();

        OrderStatusChange first = lastChange(order);
        assertEquals(1, order.getStatusHistory().size());
        assertNull(first.getFromStatus());
        assertEquals(OrderStatus.PENDING_PAYMENT, first.getToStatus());
        assertEquals(OrderActorType.BUYER, first.getActorType());
        assertEquals(BUYER_ID, first.getActorId());
    }

    @Test
    void firstRevealIsRecordedOnlyOnce() {
        Order order = autoDeliveredOrder();

        order.recordFirstReveal(CURRENT);
        order.recordFirstReveal(LATER);

        assertEquals(CURRENT, order.getFirstRevealedAt());
    }

    @Test
    void beginPaymentRecordsTheBuyerAtThatMoment() {
        Order order = pendingOrder();
        Instant startedAt = CURRENT.plusSeconds(30);

        order.beginPayment(BUYER_ID, PaymentMethod.EXTERNAL, feePolicyImpl, startedAt);

        OrderStatusChange change = lastChange(order);
        assertEquals(OrderStatus.PENDING_PAYMENT, change.getFromStatus());
        assertEquals(OrderStatus.PROCESSING_PAYMENT, change.getToStatus());
        assertEquals(startedAt, change.getOccurredAt());   // catches the createdAt bug
    }

    @Test
    void beginPaymentWithBalanceZeroesBuyerFeeAndUpdatesTotalAmount() {
        Order order = pendingOrder();
        BigDecimal lineTotal = order.getOrderItem().getLineTotal();
        assertTrue(order.getBuyerFee().signum() > 0);

        order.beginPayment(BUYER_ID, PaymentMethod.BALANCE, feePolicyImpl, CURRENT);

        assertEquals(PaymentMethod.BALANCE, order.getPaymentMethod());
        assertEquals(0, BigDecimal.ZERO.compareTo(order.getBuyerFee()));
        assertEquals(0, lineTotal.compareTo(order.getTotalAmount()));
    }

    @Test
    void rejectedTransitionRecordsNothing() {
        Order order = pendingOrder();

        assertThrows(InvalidOrderTransitionException.class,
                () -> order.startFulfillment(ListingFixtures.SELLER_ID, LATER));

        assertEquals(1, order.getStatusHistory().size());
    }

}
