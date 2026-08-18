package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.global_enums.FulfillmentState;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

public class OrderTest {

    private static final Instant EXPIRATION = Instant.parse("2026-07-24T00:31:00Z");
    private static final Instant CURRENT = Instant.parse("2026-08-17T21:41:00Z");
    @Test
    void pendingOrderCanExpireAfterDeadline(){
        Order order = pendingOrder();

        assertTrue(order.canExpireAt(EXPIRATION.plusSeconds(1)));
    }

    @Test
    void pendingOrderCannotExpireBeforeDeadline(){
        Order order = pendingOrder();

        assertFalse(order.canExpireAt(EXPIRATION.minusSeconds(5)));
    }

    @Test
    void capturedOrderCannotExpire(){
        Order order = pendingOrder();
        order.setPaymentStatus(PaymentStatus.CAPTURED);

        assertFalse(order.canExpireAt(EXPIRATION.plusSeconds(5)));
    }

    @Test
    void markExpiredChangesOrderAndFulfillmentStates(){
        Order order = pendingOrder();

        order.markExpired(EXPIRATION.plusSeconds(1));

        assertEquals(OrderStatus.EXPIRED, order.getOrderStatus());
        assertEquals(FulfillmentState.CANCELLED, order.getFulfillmentStatus());
    }

//    state transition checks
    @Test
    void confirmedOrderCanStartFulfillment(){
        Order order = new Order();
        order.setPaymentStatus(PaymentStatus.CAPTURED);
        order.setOrderStatus(OrderStatus.CONFIRMED);
        order.setFulfillmentStatus(FulfillmentState.AWAITING_SELLER);

        order.startFulfillment();

        assertEquals(OrderStatus.IN_FULFILLMENT, order.getOrderStatus());
        assertEquals(FulfillmentState.IN_PROGRESS, order.getFulfillmentStatus());
    }

    @Test
    void unconfirmedOrderCannotStartFulfillment(){
        Order order = new Order();
        order.setPaymentStatus(PaymentStatus.PROCESSING);
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setFulfillmentStatus(FulfillmentState.NOT_STARTED);

        assertThrows(IllegalStateException.class, order::startFulfillment);
    }

    @Test
    void inProgressOrderCanBeDelivered(){
        Order order = new Order();
        Instant now = Instant.now();
        order.setOrderStatus(OrderStatus.IN_FULFILLMENT);
        order.setFulfillmentStatus(FulfillmentState.IN_PROGRESS);

        order.deliver(now);

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertEquals(FulfillmentState.DELIVERED, order.getFulfillmentStatus());
        assertEquals(now, order.getDeliveredAt());
    }

    @Test
    void notInProgressOrderCannotBeDelivered(){
        Order order = new Order();
        Instant now = Instant.now();
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setFulfillmentStatus(FulfillmentState.AWAITING_SELLER);

        assertThrows(IllegalStateException.class, () -> order.deliver(now));
    }

    @Test
    void deliveredOrderCanBeCompleted(){
        Order order = new Order();
        order.setOrderStatus(OrderStatus.DELIVERED);
        order.setFulfillmentStatus(FulfillmentState.DELIVERED);

        order.complete(CURRENT);

        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(FulfillmentState.ACCEPTED, order.getFulfillmentStatus());
        assertEquals(CURRENT, order.getCompletedAt());
    }

    @Test
    void notDeliveredOrderCannotBeCompleted(){
        Order order = new Order();
        Instant now = Instant.now();
        order.setOrderStatus(OrderStatus.IN_FULFILLMENT);
        order.setFulfillmentStatus(FulfillmentState.IN_PROGRESS);

        assertThrows(IllegalStateException.class, () -> order.complete(now));
    }

    private Order pendingOrder() {
        Order order = new Order();
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setPaymentStatus(PaymentStatus.NOT_STARTED);
        order.setFulfillmentStatus(FulfillmentState.NOT_STARTED);
        order.setExpiresAt(EXPIRATION);
        return order;
    }
}
