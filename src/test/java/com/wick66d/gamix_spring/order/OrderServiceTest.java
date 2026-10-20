package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.events.ListingInventoryChangedEvent;
import com.wick66d.gamix_spring.exception.SelfPurchaseNotAllowedException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.store.listing.ListingFixtures;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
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
import java.util.Optional;
import java.util.UUID;

import static com.wick66d.gamix_spring.order.OrderFixtures.pendingOrder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {
    private static final Instant NOW =
            Instant.parse("2026-08-29T09:00:00Z");

    private static final UUID ORDER_ID = UUID.fromString("40000000-0000-0000-0000-000000000004");
    private static final UUID BUYER_ID =
            UUID.fromString("70000000-0000-0000-0000-000000000007");

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ListingRepository listingRepository;
    private final OrderMapper orderMapper = new OrderMapperImpl();
    @Mock
    private ApplicationEventPublisher events;

    private OrderService serviceAt(Instant now) {
        return new OrderService(orderRepository, listingRepository, events, orderMapper,
                Clock.fixed(now, ZoneOffset.UTC), Duration.ofMinutes(15));
    }

    @Test
    void buyNowCreatesPendingOrderAndReservesStock() {
//        Arrange
        Listing listing = ListingFixtures.activeListing();
        when(listingRepository.findByIdForUpdate(listing.getId()))
                .thenReturn(Optional.of(listing));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        //        Act
        OrderResponse response = serviceAt(NOW).buyNow(OrderFixtures.BUYER_ID, ListingFixtures.LISTING_ID, 2L);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        Order order = captor.getValue();

        assertEquals(OrderStatus.PENDING_PAYMENT, order.getOrderStatus());
        assertEquals(NOW, order.getCreatedAt());
        assertEquals(NOW.plus(Duration.ofMinutes(15)), order.getExpiresAt());
        assertEquals(new BigDecimal("22.00"), order.getTotalAmount());

        assertEquals(ListingFixtures.STOCK - 2, listing.getQuantityInStock());
        assertEquals(Long.valueOf(2L), listing.getActiveReservations().get(order.getReservationId()));
        verify(events).publishEvent(any(ListingInventoryChangedEvent.class));

        // Assert: the response describes that order
        assertEquals(OrderFixtures.BUYER_ID, response.buyerId());
        assertEquals(OrderStatus.PENDING_PAYMENT, response.orderStatus());
        assertEquals(order.getExpiresAt(), response.expiresAt());
        assertEquals(ListingFixtures.LISTING_ID, response.orderItem().listingId());
        assertEquals(new BigDecimal("20.00"), response.orderItem().lineTotal());
    }

    @Test
    void buyNowRejectsPurchasingOwnListing() {
//        Arrange
        Listing listing = ListingFixtures.activeListing();

        when(listingRepository.findByIdForUpdate(ListingFixtures.LISTING_ID))
                .thenReturn(Optional.of(listing));

//      Act and assert
        assertThrows(SelfPurchaseNotAllowedException.class, () -> serviceAt(NOW).buyNow(ListingFixtures.SELLER_ID, ListingFixtures.LISTING_ID, 2L));

        assertEquals(10L, listing.getQuantityInStock());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void expireRestoresStockAndMarksOrderExpired() {
//        Arrange
        Instant now = Instant.parse("2026-07-29T19:30:00Z");
        long reservedQuantity = 2L;

        Listing listing = ListingFixtures.activeListing();
        listing.reserveStock(OrderFixtures.RESERVATION_ID, reservedQuantity, now);
        assertEquals(ListingFixtures.STOCK - reservedQuantity,
                listing.getQuantityInStock());

        Order order = Order.createPendingOrder(OrderFixtures.createOrderDetails(),
                OrderFixtures.createListingSnapshot(), OrderFixtures.quantity);

        when(orderRepository.findById(ORDER_ID))
                .thenReturn(Optional.of(order));

        when(listingRepository.findByIdForUpdate(order.getOrderItem().getListingId()))
                .thenReturn(Optional.of(listing));


//        Act
        serviceAt(OrderFixtures.EXPIRATION.plusSeconds(1)).expire(ORDER_ID);

//        Assert
        assertEquals(ListingFixtures.STOCK, listing.getQuantityInStock());
        assertFalse(listing.getActiveReservations().containsKey(OrderFixtures.RESERVATION_ID));

        assertEquals(OrderStatus.EXPIRED, order.getOrderStatus());

        verify(listingRepository).findByIdForUpdate(order.getOrderItem().getListingId());
    }

    @Test
    void expireDoesNothingBeforeDeadline() {
        Order order = OrderFixtures.pendingOrder();

        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(OrderFixtures.EXPIRATION.minusSeconds(1)).expire(ORDER_ID);

        assertEquals(OrderStatus.PENDING_PAYMENT, order.getOrderStatus());
        verifyNoInteractions(listingRepository);
    }

    //    Seller fulfillment
    @Test
    void sellerCanStartFulfillment() {
        UUID orderId = UUID.randomUUID();
        Order order = OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()));

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        serviceAt(NOW).startFulfillment(orderId, ListingFixtures.SELLER_ID);

        assertEquals(OrderStatus.IN_FULFILLMENT, order.getOrderStatus());
    }

    @Test
    void buyerCannotStartFulfillment() {
        UUID orderId = UUID.randomUUID();
        Order order = OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()));

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(UnauthorizedException.class, () -> serviceAt(NOW).startFulfillment(orderId, BUYER_ID));
        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
    }

//    Buyer confirmation

    @Test
    void buyerCanCompleteOrder() {
        Instant confirmedAt = OrderFixtures.LATER.plusSeconds(60);
        Order order = OrderFixtures.deliveredOrder(ListingFixtures.SELLER_ID,
                OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()))));

        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        serviceAt(confirmedAt).confirmDelivery(ORDER_ID, OrderFixtures.BUYER_ID);

        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(confirmedAt, order.getCompletedAt());
    }

    @Test
    void otherBuyerCannotCompleteOrder() {
        UUID orderId = UUID.randomUUID();
        UUID otherBuyer = UUID.randomUUID();
        Order order = OrderFixtures.deliveredOrder(ListingFixtures.SELLER_ID,
                OrderFixtures.inFulfillmentOrder(ListingFixtures.SELLER_ID, OrderFixtures.confirmedOrder(OrderFixtures.processingOrder(pendingOrder()))));

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(UnauthorizedException.class, () -> serviceAt(NOW).confirmDelivery(orderId, otherBuyer));

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertNull(order.getCompletedAt());
    }
}
