package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.global_enums.FulfillmentState;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

public class OrderTest {

    private static final Instant EXPIRATION = Instant.parse("2026-07-24T00:31:00Z");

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

    private Order pendingOrder() {
        Order order = new Order();
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setPaymentStatus(PaymentStatus.NOT_STARTED);
        order.setFulfillmentStatus(FulfillmentState.NOT_STARTED);
        order.setExpiresAt(EXPIRATION);
        return order;
    }
}
