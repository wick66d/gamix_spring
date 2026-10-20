package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.InvalidOrderTransitionException;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.store.listing.ListingFixtures;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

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

        order.deliver(ListingFixtures.SELLER_ID, deliveredAt);

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertEquals(deliveredAt, order.getDeliveredAt());
    }

    @Test
    void notInProgressOrderCannotBeDelivered() {
        Order order = OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()));

        assertThrows(InvalidOrderTransitionException.class, () -> order.deliver(ListingFixtures.SELLER_ID, CURRENT));
    }

    @Test
    void deliveredOrderCanBeCompleted() {
        Order order = OrderFixtures.deliveredOrder(ListingFixtures.SELLER_ID, OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()))));
        Instant completedAt = LATER.plusSeconds(20);

        order.complete(completedAt);


        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(completedAt, order.getCompletedAt());
    }

    @Test
    void notDeliveredOrderCannotBeCompleted() {
        Order order = OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));

        assertThrows(InvalidOrderTransitionException.class, () -> order.complete(LATER.plusSeconds(500)));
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
    void beginPaymentRecordsTheBuyerAtThatMoment() {
        Order order = pendingOrder();
        Instant startedAt = CURRENT.plusSeconds(30);

        order.beginPayment(BUYER_ID, startedAt);

        OrderStatusChange change = lastChange(order);
        assertEquals(OrderStatus.PENDING_PAYMENT, change.getFromStatus());
        assertEquals(OrderStatus.PROCESSING_PAYMENT, change.getToStatus());
        assertEquals(startedAt, change.getOccurredAt());   // catches the createdAt bug
    }

    @Test
    void rejectedTransitionRecordsNothing() {
        Order order = pendingOrder();

        assertThrows(InvalidOrderTransitionException.class,
                () -> order.startFulfillment(ListingFixtures.SELLER_ID, LATER));

        assertEquals(1, order.getStatusHistory().size());
    }

}
