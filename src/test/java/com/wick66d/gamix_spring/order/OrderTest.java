package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.InvalidOrderDetailsException;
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
    void inFulfillmentOrderCantStartRefund() {
        Order order = OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));

        assertThrows(InvalidOrderTransitionException.class, () -> order.startRefund(RefundDecision.sellerDidNotAnswerDispute(), LATER));
    }

    @Test
    void unconfirmedOrderCannotStartFulfillment() {
        Order order = OrderFixtures.processingOrder(pendingOrder());
        assertThrows(InvalidOrderTransitionException.class, () -> order.startFulfillment(ListingFixtures.SELLER_ID, CURRENT, DELIVER_BY));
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
                () -> order.startFulfillment(ListingFixtures.SELLER_ID, LATER, DELIVER_BY));

        assertEquals(1, order.getStatusHistory().size());
    }

    //acceptBy setting, validation & clearing
    @Test
    void markPaidOrderCreatesAcceptByWindow() {
        Order order = OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()));

        assertNotNull(order.getAcceptBy());
        assertEquals(0, order.getAcceptBy().compareTo(ACCEPT_BY));
    }

    @Test
    void startFulfillmentOrderCreatesDeliverByWindow() {
        Order order = inFulfillmentOrder(SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));
        assertNotNull(order.getDeliverBy());
    }

    @Test
    void lateSellerCanStillDeliverUntilTheBuyerDisputes() {
        Order order = inFulfillmentOrder(SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder())));
        Instant afterDeadline = DELIVER_BY.plus(Duration.ofHours(4));

        order.deliver(SELLER_ID, afterDeadline, afterDeadline.plus(Duration.ofHours(72)));

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertEquals(afterDeadline, order.getDeliveredAt());
        assertNull(order.getDeliverBy());
    }

    @Test
    void sellerCannotDeliverADisputedOrder() {
        Order order = disputedOrder(BUYER_ID, inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder()))));

        assertThrows(InvalidOrderTransitionException.class, () -> order.deliver(SELLER_ID, LATER, AUTO_COMPLETE_AT));

        assertEquals(OrderStatus.DISPUTED, order.getOrderStatus());
    }

    @Test
    void orderIsOverdueOnlyWhileInFulfillmentPastDeliverBy() {
        Order order = inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder())));

        assertFalse(order.isOverdueAt(DELIVER_BY.minusSeconds(1)));
        assertTrue(order.isOverdueAt(DELIVER_BY));

        order.deliver(SELLER_ID, DELIVER_BY.plusSeconds(1), DELIVER_BY.plus(Duration.ofHours(72)));
        assertFalse(order.isOverdueAt(DELIVER_BY.plusSeconds(2)));   // delivered late: being late is no longer a reason
    }

    @Test
    void disputedOrderThatWasNeverCompletedIsNotCompleted() {
        Order order = OrderFixtures.disputedOrder(BUYER_ID, OrderFixtures.manualDeliveredOrder());

        assertFalse(order.wasCompleted());
    }

    @Test
    void completedOrderThatWasCompletedNowIsCompleted() {
        Order order = OrderFixtures.completedOrder(BUYER_ID, OrderFixtures.manualDeliveredOrder(), CURRENT);

        assertTrue(order.wasCompleted());
    }

    @Test
    void completedOrderThatWasCompletedYesterdayIsCompleted() {
        Order order = OrderFixtures.completedOrder(BUYER_ID, OrderFixtures.manualDeliveredOrder(), CURRENT.minus(Duration.ofHours(24L)));

        assertTrue(order.wasCompleted());
    }

    //Refunds: every decision starts from exactly one status

    @Test
    void confirmedOrderIsRefundedOnceTheSellersTimeToStartIsOver() {
        Order order = confirmedOrder(processingOrder(pendingOrder()));

        order.startRefund(RefundDecision.sellerDidNotStart(), ACCEPT_BY);

        assertEquals(OrderStatus.REFUND_PENDING, order.getOrderStatus());
        assertEquals(ACCEPT_BY, order.getRefundStartedAt());
        assertNull(order.getAcceptBy());
        assertNull(order.getResolvedDisputeAt());   // there was no dispute
    }

    @Test
    void confirmedOrderIsNotRefundedWhileTheSellerCanStillStart() {
        Order order = confirmedOrder(processingOrder(pendingOrder()));

        assertThrows(InvalidOrderTransitionException.class,
                () -> order.startRefund(RefundDecision.sellerDidNotStart(), ACCEPT_BY.minusSeconds(1)));

        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
        assertEquals(ACCEPT_BY, order.getAcceptBy());
    }

    @Test
    void disputedOrderIsRefundedByWhoeverEndedTheDispute() {
        UUID adminId = UUID.randomUUID();

        for (RefundDecision decision : List.of(
                RefundDecision.sellerAcceptedDispute(SELLER_ID),
                RefundDecision.sellerDidNotAnswerDispute(),
                RefundDecision.buyerWonDispute(adminId, "The key was already used"))) {
            Order order = disputedOrder(BUYER_ID, manualDeliveredOrder());

            order.startRefund(decision, LATER);

            assertEquals(OrderStatus.REFUND_PENDING, order.getOrderStatus());
            assertEquals(LATER, order.getResolvedDisputeAt());

            OrderStatusChange change = lastChange(order);
            assertEquals(OrderStatus.DISPUTED, change.getFromStatus());
            assertEquals(OrderStatus.REFUND_PENDING, change.getToStatus());
            assertEquals(decision.actorType(), change.getActorType());
            assertEquals(decision.actorId(), change.getActorId());
            assertEquals(decision.reason(), change.getReason());
        }
    }

    @Test
    void adminCannotRefundADisputedOrderAroundTheDispute() {
        Order order = disputedOrder(BUYER_ID, manualDeliveredOrder());

        assertThrows(InvalidOrderTransitionException.class,
                () -> order.startRefund(RefundDecision.afterCompletion(UUID.randomUUID(), "Chargeback"), LATER));

        assertEquals(OrderStatus.DISPUTED, order.getOrderStatus());
    }

    @Test
    void completedOrderIsOnlyRefundedByAnAdmin() {
        Order order = completedOrder(BUYER_ID, manualDeliveredOrder(), LATER);

        assertThrows(InvalidOrderTransitionException.class,
                () -> order.startRefund(RefundDecision.sellerAcceptedDispute(SELLER_ID), LATER));

        order.startRefund(RefundDecision.afterCompletion(UUID.randomUUID(), "Chargeback"), LATER);

        assertEquals(OrderStatus.REFUND_PENDING, order.getOrderStatus());
        assertTrue(order.wasCompleted());           // the ledger needs this to take the money back from the seller
    }

    @Test
    void refundCannotStartTwice() {
        Order order = refundPendingOrder(disputedOrder(BUYER_ID, manualDeliveredOrder()));

        assertThrows(InvalidOrderTransitionException.class,
                () -> order.startRefund(RefundDecision.sellerDidNotAnswerDispute(), LATER));
    }

    @Test
    void onlyAPendingRefundCanFinish() {
        Order order = disputedOrder(BUYER_ID, manualDeliveredOrder());
        assertThrows(InvalidOrderTransitionException.class, () -> order.markRefund(LATER));

        refundPendingOrder(order).markRefund(LATER);

        assertEquals(OrderStatus.REFUNDED, order.getOrderStatus());
        assertEquals(LATER, order.getRefundedAt());
        assertFalse(order.wasCompleted());
    }

    //Disputes

    @Test
    void disputeWonByTheSellerCompletesTheOrder() {
        UUID adminId = UUID.randomUUID();
        Order order = disputedOrder(BUYER_ID, manualDeliveredOrder());

        order.resolveDisputeForSeller(adminId, "Screenshot shows the trade", LATER, DELIVER_BY);

        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(LATER, order.getResolvedDisputeAt());
        assertEquals(LATER, order.getCompletedAt());
        assertTrue(order.wasCompleted());

        OrderStatusChange change = lastChange(order);
        assertEquals(OrderActorType.ADMIN, change.getActorType());
        assertEquals(adminId, change.getActorId());
        assertEquals("Screenshot shows the trade", change.getReason());
    }

    @Test
    void sellerWhoWinsBeforeDeliveringGoesBackToWork() {
        Order order = disputedOrder(BUYER_ID, inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder()))));
        Instant newDeliverBy = LATER.plus(Duration.ofHours(12));
        assertThrows(InvalidOrderDetailsException.class,
                () -> order.resolveDisputeForSeller(UUID.randomUUID(), "No deadline", LATER, null));

        order.resolveDisputeForSeller(UUID.randomUUID(), "The seller still has time", LATER, newDeliverBy);

        assertEquals(OrderStatus.IN_FULFILLMENT, order.getOrderStatus());
        assertEquals(newDeliverBy, order.getDeliverBy());
        assertEquals(LATER, order.getResolvedDisputeAt());
        assertFalse(order.wasCompleted());
        assertEquals(OrderStatus.DISPUTED, lastChange(order).getFromStatus());
        assertEquals("The seller still has time", lastChange(order).getReason());
    }

    @Test
    void orderCanBeDisputedAgainAfterTheSellerWentBackToWork() {
        Order order = disputedOrder(BUYER_ID, inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder()))));
        order.resolveDisputeForSeller(UUID.randomUUID(), "The seller still has time", LATER, DELIVER_BY);

        order.openDispute(BUYER_ID, DELIVER_BY);

        assertEquals(OrderStatus.DISPUTED, order.getOrderStatus());
        assertEquals(DELIVER_BY, order.getDisputedAt());
        assertNull(order.getResolvedDisputeAt());
    }

    @Test
    void onlyADisputedOrderCanBeResolvedForTheSeller() {
        Order delivered = manualDeliveredOrder();
        Order refunding = refundPendingOrder(disputedOrder(BUYER_ID, manualDeliveredOrder()));

        assertThrows(InvalidOrderTransitionException.class,
                () -> delivered.resolveDisputeForSeller(UUID.randomUUID(), "note", LATER, DELIVER_BY));
        assertThrows(InvalidOrderTransitionException.class,
                () -> refunding.resolveDisputeForSeller(UUID.randomUUID(), "note", LATER, DELIVER_BY));
    }

    @Test
    void openingADisputeIsWrittenToTheHistory() {
        Order order = disputedOrder(BUYER_ID, manualDeliveredOrder());

        OrderStatusChange change = lastChange(order);
        assertEquals(OrderStatus.DELIVERED, change.getFromStatus());
        assertEquals(OrderStatus.DISPUTED, change.getToStatus());
        assertEquals(OrderActorType.BUYER, change.getActorType());
        assertEquals(BUYER_ID, change.getActorId());
    }

    @Test
    void unpaidUnstartedOrCompletedOrderCannotBeDisputed() {
        Order pending = pendingOrder();
        Order confirmed = confirmedOrder(processingOrder(pendingOrder()));
        Order completed = completedOrder(BUYER_ID, manualDeliveredOrder(), LATER);

        assertThrows(InvalidOrderTransitionException.class, () -> pending.openDispute(BUYER_ID, LATER));
        assertThrows(InvalidOrderTransitionException.class, () -> confirmed.openDispute(BUYER_ID, LATER));
        assertThrows(InvalidOrderTransitionException.class, () -> completed.openDispute(BUYER_ID, LATER));

        //the automatic refund still has its deadline
        assertEquals(ACCEPT_BY, confirmed.getAcceptBy());
    }


}
