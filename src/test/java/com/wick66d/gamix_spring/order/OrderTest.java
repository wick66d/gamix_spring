package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.InvalidOrderTransitionException;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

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
        Order order = OrderFixtures.inFulfillmentOrder(OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));

        assertEquals(OrderStatus.IN_FULFILLMENT, order.getOrderStatus());
    }

    @Test
    void unconfirmedOrderCannotStartFulfillment() {
        Order order = OrderFixtures.processingOrder(pendingOrder());

        assertThrows(InvalidOrderTransitionException.class, order::startFulfillment);
    }

    @Test
    void inProgressOrderCanBeDelivered() {
        Order order = OrderFixtures.inFulfillmentOrder(OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));
        Instant deliveredAt = LATER.plusSeconds(20);

        order.deliver(deliveredAt);

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertEquals(deliveredAt, order.getDeliveredAt());
    }

    @Test
    void notInProgressOrderCannotBeDelivered() {
        Order order = OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()));

        assertThrows(InvalidOrderTransitionException.class, () -> order.deliver(CURRENT));
    }

    @Test
    void deliveredOrderCanBeCompleted() {
        Order order = OrderFixtures.deliveredOrder(OrderFixtures.inFulfillmentOrder(OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()))));
        Instant completedAt = LATER.plusSeconds(20);

        order.complete(completedAt);


        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(completedAt, order.getCompletedAt());
    }

    @Test
    void notDeliveredOrderCannotBeCompleted() {
        Order order = OrderFixtures.inFulfillmentOrder(OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));

        assertThrows(InvalidOrderTransitionException.class, () -> order.complete(LATER.plusSeconds(500)));
    }


}
