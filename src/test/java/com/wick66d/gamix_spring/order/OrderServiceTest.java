package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.store.CategoryType;
import com.wick66d.gamix_spring.store.DeliveredCodes;
import com.wick66d.gamix_spring.store.ListingInventory;
import com.wick66d.gamix_spring.store.ListingType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;

import static com.wick66d.gamix_spring.order.OrderFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {
    private static final Instant NOW =
            Instant.parse("2026-12-22T09:00:00Z");
    private static final Duration PAYMENT_WINDOW = Duration.ofMinutes(15);
    private static final UUID ORDER_ID = UUID.fromString("40000000-0000-0000-0000-000000000004");


    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ListingInventory listingInventory;
    @Mock
    private DeliveredCodes deliveredCodes;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    private final FeePolicyImpl feePolicyImpl = OrderFixtures.feePolicyImpl;
    private final Duration AUTO_DELIVERY_WINDOW = Duration.ofHours(24);
    private final Duration INGAME_MANUAL_DELIVERY_WINDOW = Duration.ofHours(72);
    private static final Duration ACCEPT_BY_WINDOW = Duration.ofHours(24);
    private static final Duration CURRENCY_FULFILLMENT_WINDOW = Duration.ofHours(12);
    private final DeliverByProperties deliverByProperties = defaultDeliverByProperties();

    private static DeliverByProperties defaultDeliverByProperties() {
        Map<CategoryType, Duration> windows = new EnumMap<>(CategoryType.class);
        for (CategoryType type : CategoryType.values()) {
            windows.put(type, Duration.ofHours(24));
        }
        windows.put(CategoryType.CURRENCY, CURRENCY_FULFILLMENT_WINDOW);
        windows.put(CategoryType.SERVICE, Duration.ofDays(7));
        return new DeliverByProperties(ACCEPT_BY_WINDOW, windows);
    }

    private final OrderMapper orderMapper = new OrderMapperImpl();

    private OrderService serviceAt(Instant now) {
        return new OrderService(orderRepository, listingInventory, deliveredCodes, orderMapper,
                Clock.fixed(now, ZoneOffset.UTC), PAYMENT_WINDOW, AUTO_DELIVERY_WINDOW, eventPublisher, INGAME_MANUAL_DELIVERY_WINDOW, deliverByProperties, feePolicyImpl);
    }

    @Test
    void buyNowCreatesPendingOrderAndReservesStock() {
//        Arrange
        when(listingInventory.reserve(LISTING_ID, 2L, NOW)).thenReturn(listingReservation());
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        //        Act
        OrderResponse response = serviceAt(NOW).buyNow(BUYER_ID, LISTING_ID, 2L);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        Order order = captor.getValue();

        assertEquals(RESERVATION_ID, order.getReservationId());
        assertEquals(OrderStatus.PENDING_PAYMENT, order.getOrderStatus());
        assertEquals(NOW, order.getCreatedAt());
        assertEquals(NOW.plus(PAYMENT_WINDOW), order.getExpiresAt());
        assertEquals(new BigDecimal("21.00"), order.getTotalAmount());

        OrderItem item = order.getOrderItem();
        assertEquals(LISTING_ID, item.getListingId());
        assertEquals(SELLER_ID, item.getSellerId());
        assertEquals(new BigDecimal("10.00"), item.getUnitPrice());
        assertEquals(new BigDecimal("20.00"), item.getLineTotal());

        assertEquals(BUYER_ID, response.buyerId());
        assertEquals(OrderStatus.PENDING_PAYMENT, response.orderStatus());
        assertEquals(LISTING_ID, response.orderItem().listingId());
    }

    @Test
    void buyNowRejectsPurchasingOwnListing() {
        when(listingInventory.reserve(LISTING_ID, 2L, NOW))
                .thenReturn(listingReservation(BUYER_ID));

//      Act and assert
        assertThrows(SelfPurchaseNotAllowedException.class, () -> serviceAt(NOW).buyNow(BUYER_ID, LISTING_ID, 2L));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void buyNowSavesNothingWhenTheListingIsUnavailable() {
        when(listingInventory.reserve(LISTING_ID, 2L, NOW))
                .thenThrow(new ListingUnavailableException("Listing is not active"));

        assertThrows(ListingUnavailableException.class,
                () -> serviceAt(NOW).buyNow(BUYER_ID, LISTING_ID, 2L));

        verify(orderRepository, never()).save(any(Order.class));
    }

    // Payment result

//    @Test
//    void captureConfirmsTheOrderAndConsumesTheReservation() {
//        Order order = processingOrder(pendingOrder());
//        Instant capturedAt = LATER;
//        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
//
//        serviceAt(capturedAt).markPaymentCaptured(ORDER_ID);
//
//        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
//        assertEquals(capturedAt, order.getPaidAt());
//        verify(listingInventory).consume(LISTING_ID, RESERVATION_ID, capturedAt);
//    }

    @Test
    void captureConfirmsAManualTradeAndConsumesTheReservation() {
        Order order = processingOrder(pendingOrder(ListingType.INGAMEMANUALTRADE));
        Instant capturedAt = LATER;
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(capturedAt).markPaymentCaptured(ORDER_ID);

        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
        assertNull(order.getDeliveredAt());
        verify(listingInventory).consume(LISTING_ID, RESERVATION_ID, capturedAt);
    }

    @Test
    void captureConfirmsAnAutoDeliveryOrderImmediately() {
        Order order = processingOrder(pendingOrder(ListingType.AUTODELIVERY));
        Instant capturedAt = LATER;
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(capturedAt).markPaymentCaptured(ORDER_ID);

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertEquals(capturedAt, order.getPaidAt());
        assertEquals(capturedAt, order.getDeliveredAt());
        assertEquals(capturedAt.plus(AUTO_DELIVERY_WINDOW), order.getAutoCompleteAt());

        verify(listingInventory).consume(LISTING_ID, RESERVATION_ID, capturedAt);
    }

    @Test
    void captureForAnOrderNotAwaitingPaymentTouchesNoStock() {
        Order order = pendingOrder();   // no payment in flight
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class,
                () -> serviceAt(LATER).markPaymentCaptured(ORDER_ID));

        // the order's guard must run before the store is touched
        verifyNoInteractions(listingInventory);
    }

    @Test
    void deliverOrderSetsAutoDeliveryDeadline() {
        Order order = inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder(ListingType.AUTODELIVERY))));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).deliverOrder(ORDER_ID, SELLER_ID);

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertEquals(LATER, order.getDeliveredAt());
        assertEquals(LATER.plus(AUTO_DELIVERY_WINDOW), order.getAutoCompleteAt());
    }

    @Test
    void deliverOrderSetsManualTradeDeadline() {
        Order order = inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder(ListingType.INGAMEMANUALTRADE))));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).deliverOrder(ORDER_ID, SELLER_ID);

        assertEquals(LATER.plus(INGAME_MANUAL_DELIVERY_WINDOW), order.getAutoCompleteAt());
    }

    @Test
    void autoCompleteSkipsOrderTheBuyerAlreadyCompleted() {
        Order order = deliveredOrder(SELLER_ID, inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder()))));
        order.completeByBuyer(BUYER_ID, LATER);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        assertDoesNotThrow(() -> serviceAt(AUTO_COMPLETE_AT.plusSeconds(60)).autoComplete(ORDER_ID));

        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(LATER, order.getCompletedAt());
        assertEquals(OrderActorType.BUYER, order.getStatusHistory().getLast().getActorType());
    }

    // Expiry

    @Test
    void expireReleasesTheReservationAndMarksTheOrderExpired() {
        Order order = pendingOrder();
        Instant afterDeadline = EXPIRATION.plusSeconds(1);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(afterDeadline).expire(ORDER_ID);

        assertEquals(OrderStatus.EXPIRED, order.getOrderStatus());
        verify(listingInventory).release(LISTING_ID, RESERVATION_ID, afterDeadline);
    }

    @Test
    void expireDoesNothingBeforeDeadline() {
        Order order = pendingOrder();
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(EXPIRATION.minusSeconds(1)).expire(ORDER_ID);

        assertEquals(OrderStatus.PENDING_PAYMENT, order.getOrderStatus());
        verifyNoInteractions(listingInventory);
    }

    // Buyer cancel

    @Test
    void cancelReleasesTheReservation() {
        Order order = pendingOrder();
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).cancelOrder(ORDER_ID, BUYER_ID);

        assertEquals(OrderStatus.CANCELLED, order.getOrderStatus());
        verify(listingInventory).release(LISTING_ID, RESERVATION_ID, LATER);
    }

    @Test
    void cancelWhilePaymentIsProcessingTouchesNoStock() {
        Order order = processingOrder(pendingOrder());
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class,
                () -> serviceAt(LATER).cancelOrder(ORDER_ID, BUYER_ID));

        assertEquals(OrderStatus.PROCESSING_PAYMENT, order.getOrderStatus());
        verifyNoInteractions(listingInventory);
    }

    // Seller fulfilment

    @Test
    void sellerCanStartFulfillment() {
        Order order = confirmedOrder(processingOrder(pendingOrder()));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).startFulfillment(ORDER_ID, SELLER_ID);

        assertEquals(OrderStatus.IN_FULFILLMENT, order.getOrderStatus());
    }

    @Test
    void buyerCannotStartFulfillment() {
        Order order = confirmedOrder(processingOrder(pendingOrder()));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        assertThrows(UnauthorizedException.class, () -> serviceAt(NOW).startFulfillment(ORDER_ID, BUYER_ID));
        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
    }

    // Buyer confirmation

    @Test
    void buyerCanCompleteByBuyerOrder() {
        Instant confirmedAt = LATER.plusSeconds(60);
        Order order = deliveredOrder(SELLER_ID,
                inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder()))));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(confirmedAt).completeOrder(ORDER_ID, BUYER_ID);

        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(confirmedAt, order.getCompletedAt());
    }

    @Test
    void otherBuyerCannotCompleteByBuyerOrder() {
        UUID otherBuyer = UUID.randomUUID();
        Order order = deliveredOrder(SELLER_ID,
                inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder()))));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        assertThrows(UnauthorizedException.class, () -> serviceAt(NOW).completeOrder(ORDER_ID, otherBuyer));

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertNull(order.getCompletedAt());
    }

    // Reveal

    @Test
    void revealReturnsTheCodesAndRecordsTheFirstReveal() {
        Order order = autoDeliveredOrder();
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(order));
        when(deliveredCodes.codesFor(RESERVATION_ID)).thenReturn(List.of("CODE-1", "CODE-2"));

        DeliveryCodeResponse response = serviceAt(NOW).revealDelivery(ORDER_ID, BUYER_ID);

        assertEquals(List.of("CODE-1", "CODE-2"), response.codes());
        assertEquals(NOW, order.getFirstRevealedAt());
        assertEquals(NOW, response.firstRevealedAt());
        assertFalse(response.toString().contains("CODE-1"));   // debug logging must not print the codes
    }

    @Test
    void revealDeliveryDoesNotWorkForDispute() {
        Order order = disputedOrder(BUYER_ID, autoDeliveredOrder());
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class, () -> serviceAt(NOW).revealDelivery(ORDER_ID, BUYER_ID));
    }

    @Test
    void revealDeliveryDoesNotWorkForRefund() {
        Order order = refundedOrder(disputedOrder(BUYER_ID, autoDeliveredOrder()));
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class, () -> serviceAt(NOW).revealDelivery(ORDER_ID, BUYER_ID));
    }

    @Test
    void secondRevealKeepsTheFirstRevealTime() {
        Order order = autoDeliveredOrder();
        order.recordFirstReveal(CURRENT);
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(order));
        when(deliveredCodes.codesFor(RESERVATION_ID)).thenReturn(List.of("CODE-1"));

        DeliveryCodeResponse response = serviceAt(NOW).revealDelivery(ORDER_ID, BUYER_ID);

        assertEquals(CURRENT, order.getFirstRevealedAt());
        assertEquals(CURRENT, response.firstRevealedAt());
    }

    @Test
    void someoneElsesOrderIsNotFoundAndNoCodesAreRead() {
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> serviceAt(NOW).revealDelivery(ORDER_ID, BUYER_ID));
        verifyNoInteractions(deliveredCodes);
    }

    @Test
    void manualTradeOrderHasNoCodesToReveal() {
        Order order = manualDeliveredOrder();
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class, () -> serviceAt(NOW).revealDelivery(ORDER_ID, BUYER_ID));
        verifyNoInteractions(deliveredCodes);
    }

    @Test
    void unpaidOrderCannotBeRevealed() {
        Order order = pendingOrder(ListingType.AUTODELIVERY);
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class, () -> serviceAt(NOW).revealDelivery(ORDER_ID, BUYER_ID));
        verifyNoInteractions(deliveredCodes);
        assertNull(order.getFirstRevealedAt());
    }

    @Test
    void deliveredOrderWithoutCodesIsAnInvariantError() {
        Order order = autoDeliveredOrder();
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(order));
        when(deliveredCodes.codesFor(RESERVATION_ID)).thenReturn(List.of());

        assertThrows(IllegalStateException.class, () -> serviceAt(NOW).revealDelivery(ORDER_ID, BUYER_ID));
        assertNull(order.getFirstRevealedAt());
    }

    // Fulfillment deadlines (acceptBy / deliverBy)

    @Test
    void captureManualTradeSetsAcceptByFromProperties() {
        Order order = processingOrder(pendingOrder(ListingType.INGAMEMANUALTRADE));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).markPaymentCaptured(ORDER_ID);

        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
        assertEquals(LATER.plus(ACCEPT_BY_WINDOW), order.getAcceptBy());
        assertNull(order.getDeliverBy());
    }

    @Test
    void captureAutoDeliveryClearsAcceptBy() {
        Order order = processingOrder(pendingOrder(ListingType.AUTODELIVERY));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).markPaymentCaptured(ORDER_ID);

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertNull(order.getAcceptBy());
        assertNull(order.getDeliverBy());
        assertEquals(LATER.plus(AUTO_DELIVERY_WINDOW), order.getAutoCompleteAt());
    }

    @Test
    void startFulfillmentSetsCategoryDeliverByAndClearsAcceptBy() {
        Order order = confirmedOrder(processingOrder(pendingOrder(ListingType.INGAMEMANUALTRADE)));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).startFulfillment(ORDER_ID, SELLER_ID);

        assertEquals(OrderStatus.IN_FULFILLMENT, order.getOrderStatus());
        assertNull(order.getAcceptBy());
        assertEquals(LATER.plus(CURRENCY_FULFILLMENT_WINDOW), order.getDeliverBy());
    }

    @Test
    void startFulfillmentAfterAcceptByThrows() {
        Order order = confirmedOrder(processingOrder(pendingOrder(ListingType.INGAMEMANUALTRADE)));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class,
                () -> serviceAt(ACCEPT_BY.plusSeconds(1)).startFulfillment(ORDER_ID, SELLER_ID));

        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
        assertNull(order.getDeliverBy());
    }

    @Test
    void deliverOrderClearsDeliverBy() {
        Order order = inFulfillmentOrder(SELLER_ID,
                confirmedOrder(processingOrder(pendingOrder(ListingType.INGAMEMANUALTRADE))));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).deliverOrder(ORDER_ID, SELLER_ID);

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertNull(order.getDeliverBy());
        assertEquals(LATER.plus(INGAME_MANUAL_DELIVERY_WINDOW), order.getAutoCompleteAt());
    }

    @Test
    void deliverOrderAfterDeliverByIsStillAccepted() {
        Order order = inFulfillmentOrder(SELLER_ID,
                confirmedOrder(processingOrder(pendingOrder(ListingType.INGAMEMANUALTRADE))));
        Instant late = DELIVER_BY.plusSeconds(1);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(late).deliverOrder(ORDER_ID, SELLER_ID);

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertEquals(late, order.getDeliveredAt());
        assertEquals(late.plus(INGAME_MANUAL_DELIVERY_WINDOW), order.getAutoCompleteAt());
    }

    // Disputes

    @Test
    void startDisputeWorksFromInFulfillmentAndDelivered() {
        Order inFulfillment = inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder())));
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(inFulfillment));
        assertFalse(serviceAt(LATER).startDispute(ORDER_ID, BUYER_ID).delivered());
        assertEquals(OrderStatus.DISPUTED, inFulfillment.getOrderStatus());
        assertEquals(LATER, inFulfillment.getDisputedAt());

        Order delivered = manualDeliveredOrder();
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(delivered));
        assertTrue(serviceAt(LATER).startDispute(ORDER_ID, BUYER_ID).delivered());
        assertEquals(OrderStatus.DISPUTED, delivered.getOrderStatus());
        assertNull(delivered.getAutoCompleteAt());
    }

    @Test
    void startDisputeTellsWhetherTheOrderWasOverdue() {
        Order onTime = inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder())));
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(onTime));
        assertFalse(serviceAt(DELIVER_BY.minusSeconds(1)).startDispute(ORDER_ID, BUYER_ID).overdue());

        Order late = inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder())));
        when(orderRepository.findByIdAndBuyerId(ORDER_ID, BUYER_ID)).thenReturn(Optional.of(late));
        DisputedOrder disputed = serviceAt(DELIVER_BY).startDispute(ORDER_ID, BUYER_ID);

        assertTrue(disputed.overdue());
        assertEquals(SELLER_ID, disputed.sellerId());
    }

    @Test
    void disputeWonByTheSellerPaysThemLikeANormalCompletion() {
        Order order = disputedOrder(BUYER_ID, manualDeliveredOrder());
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).resolveDisputeForSeller(ORDER_ID, UUID.randomUUID(), "Trade is proven");

        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        verify(eventPublisher).publishEvent(new OrderCompletedEvent(order.getId(), SELLER_ID, order.getCurrency(),
                order.getTotalAmount(), order.getSellerNet(), order.getCommission(), order.getBuyerFee()));
    }

    @Test
    void disputeWonBeforeDeliveryMovesNoMoney() {
        Order order = disputedOrder(BUYER_ID, inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder()))));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(LATER).resolveDisputeForSeller(ORDER_ID, UUID.randomUUID(), "The seller still has time");

        assertEquals(OrderStatus.IN_FULFILLMENT, order.getOrderStatus());
        assertEquals(LATER.plus(CURRENCY_FULFILLMENT_WINDOW), order.getDeliverBy());
        verifyNoInteractions(eventPublisher);
    }

    // Refunds

    @Test
    void refundEventSaysWhetherTheSellerWasAlreadyPaid() {
        Order beforeCompletion = refundPendingOrder(disputedOrder(BUYER_ID, manualDeliveredOrder()));
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(beforeCompletion));
        serviceAt(LATER).markAsRefunded(ORDER_ID);

        Order afterCompletion = completedOrder(BUYER_ID, manualDeliveredOrder(), CURRENT);
        afterCompletion.startRefund(RefundDecision.afterCompletion(UUID.randomUUID(), "Chargeback"), LATER);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(afterCompletion));
        serviceAt(LATER).markAsRefunded(ORDER_ID);

        ArgumentCaptor<OrderRefundedEvent> events = ArgumentCaptor.forClass(OrderRefundedEvent.class);
        verify(eventPublisher, times(2)).publishEvent(events.capture());
        assertEquals(List.of(false, true), events.getAllValues().stream().map(OrderRefundedEvent::wasCompleted).toList());
    }

    // Expiration queries

    @Test
    void findExpiredAcceptByOrdersQueriesConfirmedAtCurrentClock() {
        Order expired = confirmedOrder(processingOrder(pendingOrder()));
        when(orderRepository.findTop100ByOrderStatusAndAcceptByLessThanEqualOrderByAcceptByAsc(
                OrderStatus.CONFIRMED, LATER)).thenReturn(List.of(expired));

        List<UUID> ids = serviceAt(LATER).findExpiredAcceptByOrders();

        assertEquals(1, ids.size());
        verify(orderRepository).findTop100ByOrderStatusAndAcceptByLessThanEqualOrderByAcceptByAsc(
                OrderStatus.CONFIRMED, LATER);
    }

    @Test
    void findExpiredDeliverByOrdersQueriesInFulfillmentAtCurrentClock() {
        Order expired = inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder())));
        when(orderRepository.findTop100ByOrderStatusAndDeliverByLessThanEqualOrderByDeliverByAsc(
                OrderStatus.IN_FULFILLMENT, LATER)).thenReturn(List.of(expired));

        List<UUID> ids = serviceAt(LATER).findExpiredDeliverByOrders();

        assertEquals(1, ids.size());
        verify(orderRepository).findTop100ByOrderStatusAndDeliverByLessThanEqualOrderByDeliverByAsc(
                OrderStatus.IN_FULFILLMENT, LATER);
    }
}
