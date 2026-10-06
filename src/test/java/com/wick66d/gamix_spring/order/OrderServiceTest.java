package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.SelfPurchaseNotAllowedException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.global_enums.Currency;
import com.wick66d.gamix_spring.global_enums.FulfillmentState;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import com.wick66d.gamix_spring.store.listing.ListingFixtures;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {
    private static final Instant NOW =
            Instant.parse("2026-08-29T09:00:00Z");
    private static final UUID BUYER_ID =
            UUID.fromString("70000000-0000-0000-0000-000000000007");

    private static final UUID SELLER_ID =
            UUID.fromString("20000000-0000-0000-0000-000000000002");

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ListingRepository listingRepository;

    private OrderService orderService;
    @Mock
    private OrderMapper orderMapper;

    @Mock
    private ApplicationEventPublisher events;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        orderService = new OrderService(orderRepository, listingRepository, events, orderMapper, fixedClock);
    }

    @Test
    void buyNowCreatesPendingOrderAndReservesStock() {
//        Arrange
        Listing listing = ListingFixtures.activeListing();

        when(listingRepository.findByIdForUpdate(listing.getId()))
                .thenReturn(Optional.of(listing));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(orderMapper.toResponse(any(Order.class)))
                .thenReturn(expectedOrderResponse());

        //        Act
        OrderResponse result = orderService.buyNow(BUYER_ID, ListingFixtures.LISTING_ID, 2L);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());

        Order savedValue = captor.getValue();

//        Assert : order state
        assertEquals(BUYER_ID, savedValue.getBuyerId());
        assertEquals(OrderStatus.PENDING_PAYMENT, savedValue.getOrderStatus());
        assertEquals(PaymentStatus.NOT_STARTED, savedValue.getPaymentStatus());
        assertEquals(FulfillmentState.NOT_STARTED, savedValue.getFulfillmentStatus());

//        Assert : listing stock
        assertEquals(ListingFixtures.STOCK - 2, listing.getQuantityInStock());

//        Assert : immutable item snapshot
        assertEquals(1L, savedValue.getOrderItem().getListingId());
        assertEquals(2L, savedValue.getOrderItem().getQuantity());
        assertEquals(new BigDecimal("20.00"), savedValue.getOrderItem().getLineTotal());

//      Assert : returned response
        assertEquals(BUYER_ID, result.buyerId());

//        Assert : repository interactions
        verify(listingRepository).findByIdForUpdate(ListingFixtures.LISTING_ID);
    }

    @Test
    void buyNowRejectsPurchasingOwnListing() {
//        Arrange
        Listing listing = ListingFixtures.activeListing();

        when(listingRepository.findByIdForUpdate(ListingFixtures.LISTING_ID))
                .thenReturn(Optional.of(listing));

//      Act and assert
        assertThrows(SelfPurchaseNotAllowedException.class, () -> orderService.buyNow(ListingFixtures.SELLER_ID, ListingFixtures.LISTING_ID, 2L));

        assertEquals(10L, listing.getQuantityInStock());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void expireRestoresStockAndMarksOrderExpired() {
//        Arrange
        UUID orderId = UUID.fromString("30000000-0000-0000-0000-000000000003");
        UUID reservationId = UUID.fromString("50000000-0000-0000-0000-000000000005");
        Instant now = Instant.parse("2026-07-29T19:30:00Z");
        long reservedQuantity = 2L;

        Listing listing = ListingFixtures.activeListing();
        listing.reserveStock(reservationId, reservedQuantity, now);
        assertEquals(ListingFixtures.STOCK - reservedQuantity,
                listing.getQuantityInStock());

        OrderItem item = new OrderItem(
                listing.getId(), listing.getTitle(), listing.getSeller().getId(),
                listing.getSeller().getUsername(),
                listing.getProduct().getId(), listing.getProduct().getName(),
                listing.getPlatform().getId(), listing.getPlatform().getName(),
                listing.getRegion().getId(), listing.getRegion().getName(),
                listing.getCategory().getId(), listing.getCategory().getName(),
                reservedQuantity,
                new BigDecimal("10.00"), new BigDecimal("20.00"));

        Order order = new Order();
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setPaymentStatus(PaymentStatus.NOT_STARTED);
        order.setFulfillmentStatus(FulfillmentState.NOT_STARTED);
        order.setReservationId(reservationId);
        order.setExpiresAt(now.minusSeconds(1));
        order.assignItem(item);

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        when(listingRepository.findByIdForUpdate(ListingFixtures.LISTING_ID))
                .thenReturn(Optional.of(listing));


//        Act
        orderService.expire(now, orderId);

//        Assert
        assertEquals(ListingFixtures.STOCK, listing.getQuantityInStock());
        assertFalse(listing.getActiveReservations().containsKey(reservationId));

        assertEquals(OrderStatus.EXPIRED, order.getOrderStatus());
        assertEquals(FulfillmentState.CANCELLED, order.getFulfillmentStatus());
        
        verify(listingRepository).findByIdForUpdate(ListingFixtures.LISTING_ID);
    }

    @Test
    void expireDoesNothingBeforeDeadline() {
        UUID orderId = UUID.fromString("40000000-0000-0000-0000-000000000003");
        Instant now = Instant.parse("2026-07-29T19:30:00Z");

        Order order = new Order();
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setPaymentStatus(PaymentStatus.NOT_STARTED);
        order.setFulfillmentStatus(FulfillmentState.NOT_STARTED);
        order.setExpiresAt(now.plusSeconds(60));

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        orderService.expire(now, orderId);

        assertEquals(OrderStatus.PENDING_PAYMENT, order.getOrderStatus());

        verifyNoInteractions(listingRepository);
    }

    //    Seller fulfillment
    @Test
    void sellerCanStartFulfillment() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();

        order.setPaymentStatus(PaymentStatus.CAPTURED);
        order.setOrderStatus(OrderStatus.CONFIRMED);
        order.setFulfillmentStatus(FulfillmentState.AWAITING_SELLER);

        OrderItem item = new OrderItem();
        item.setSellerId(SELLER_ID);
        order.assignItem(item);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        orderService.startFulfillment(orderId, SELLER_ID);

        assertEquals(FulfillmentState.IN_PROGRESS, order.getFulfillmentStatus());
        assertEquals(OrderStatus.IN_FULFILLMENT, order.getOrderStatus());
    }

    @Test
    void buyerCannotStartFulfillment() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();

        order.setPaymentStatus(PaymentStatus.CAPTURED);
        order.setOrderStatus(OrderStatus.CONFIRMED);
        order.setFulfillmentStatus(FulfillmentState.AWAITING_SELLER);

        OrderItem item = new OrderItem();
        item.setSellerId(SELLER_ID);
        order.assignItem(item);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(UnauthorizedException.class, () -> orderService.startFulfillment(orderId, BUYER_ID));

        assertEquals(PaymentStatus.CAPTURED, order.getPaymentStatus());
        assertEquals(FulfillmentState.AWAITING_SELLER, order.getFulfillmentStatus());
        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
    }

//    Buyer confirmation

    @Test
    void buyerCanCompleteOrder() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();

        order.setOrderStatus(OrderStatus.DELIVERED);
        order.setFulfillmentStatus(FulfillmentState.DELIVERED);
        order.setBuyerId(BUYER_ID);


        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        Instant now = Instant.parse("2026-07-29T19:30:00Z");

        orderService.confirmDelivery(orderId, BUYER_ID, now);

        assertEquals(FulfillmentState.ACCEPTED, order.getFulfillmentStatus());
        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(now, order.getCompletedAt());
    }

    @Test
    void otherBuyerCannotCompleteOrder() {
        UUID orderId = UUID.randomUUID();
        UUID otherBuyer = UUID.randomUUID();
        Order order = new Order();

        order.setOrderStatus(OrderStatus.DELIVERED);
        order.setFulfillmentStatus(FulfillmentState.DELIVERED);
        order.setBuyerId(BUYER_ID);


        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        Instant now = Instant.parse("2026-07-29T19:30:00Z");

        assertThrows(UnauthorizedException.class, () -> orderService.confirmDelivery(orderId, otherBuyer, now));

        assertEquals(FulfillmentState.DELIVERED, order.getFulfillmentStatus());
        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertNull(order.getCompletedAt());
    }

    private OrderResponse expectedOrderResponse() {
        OrderItemResponse itemResponse = new OrderItemResponse(
                null,
                1L,
                "Test listing",
                SELLER_ID,
                "seller",
                1L,
                "World of Warcraft",
                1L,
                "Gold",
                1L,
                "PC",
                1L,
                "EU",
                2L,
                new BigDecimal("10.00"),
                new BigDecimal("20.00"),
                null
        );

        return new OrderResponse(
                null,
                BUYER_ID,
                OrderStatus.PENDING_PAYMENT,
                PaymentStatus.NOT_STARTED,
                FulfillmentState.NOT_STARTED,
                Currency.EUR,
                new BigDecimal("20.00"),
                new BigDecimal("2"),
                new BigDecimal("22.00"),
                null,
                null,
                null,
                itemResponse
        );
    }
}
