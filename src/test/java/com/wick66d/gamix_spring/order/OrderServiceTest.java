package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.SelfPurchaseNotAllowedException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.global_enums.*;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.ListingRepository;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {
    private static final UUID BUYER_ID =
            UUID.fromString("10000000-0000-0000-0000-000000000001");

    private static final UUID SELLER_ID =
            UUID.fromString("20000000-0000-0000-0000-000000000002");

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ListingRepository listingRepository;

    private OrderService orderService;
    @Mock
    private OrderMapper orderMapper;

    @BeforeEach
    void setUp(){
        orderService = new OrderService(orderRepository, listingRepository, orderMapper);
    }

    @Test
    void buyNowCreatesPendingOrderAndReservesStock(){
//        Arrange
        Listing listing = activeListing(10L);

        when(listingRepository.findById(1L))
                .thenReturn(Optional.of(listing));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(orderMapper.toResponse(any(Order.class)))
                .thenReturn(expectedOrderResponse());

        //        Act
        OrderResponse result = orderService.buyNow(BUYER_ID, 1L, 2L);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());

        Order savedValue = captor.getValue();

//        Assert : order state
        assertEquals(BUYER_ID, savedValue.getBuyerId());
        assertEquals(OrderStatus.PENDING_PAYMENT, savedValue.getOrderStatus());
        assertEquals(PaymentStatus.NOT_STARTED, savedValue.getPaymentStatus());
        assertEquals(FulfillmentState.NOT_STARTED, savedValue.getFulfillmentStatus());

//        Assert : listing stock
        assertEquals(8L, listing.getQuantityInStock());

//        Assert : immutable item snapshot
        assertEquals(1L, savedValue.getOrderItem().getListingId());
        assertEquals(2L, savedValue.getOrderItem().getQuantity());
        assertEquals(new BigDecimal("20.00"), savedValue.getOrderItem().getLineTotal());

//      Assert : returned response
        assertEquals(BUYER_ID, result.buyerId());

//        Assert : repository interactions
        verify(listingRepository).findById(1L);
    }

    @Test
    void buyNowRejectsPurchasingOwnListing(){
//        Arrange
        Listing listing = activeListing(10L);

        when(listingRepository.findById(1L))
                .thenReturn(Optional.of(listing));

//      Act and assert
        assertThrows(SelfPurchaseNotAllowedException.class, () -> orderService.buyNow(SELLER_ID, 1L, 2L));

        assertEquals(10L, listing.getQuantityInStock());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void expireRestoresStockAndMarksOrderExpired(){
//        Arrange
        UUID orderId = UUID.fromString("30000000-0000-0000-0000-000000000003");

        Instant now = Instant.parse("2026-07-29T19:30:00Z");

        Listing listing = activeListing(8L);

        OrderItem item = new OrderItem(1L, "Test listing",  SELLER_ID, "seller",
                1L, "World of Warcraft",
                1L, "PC",
                1L, "EU",
                1L, "Gold",
                2L,
                new BigDecimal("10.00"), new BigDecimal("20.00"));

        Order order = new Order();
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setPaymentStatus(PaymentStatus.NOT_STARTED);
        order.setFulfillmentStatus(FulfillmentState.NOT_STARTED);
        order.setExpiresAt(now.minusSeconds(1));
        order.assignItem(item);

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        when(listingRepository.findById(1L)).thenReturn(Optional.of(listing));


//        Act
        orderService.expire(now, orderId);

//        Assert
        assertEquals(10L, listing.getQuantityInStock());
        assertEquals(OrderStatus.EXPIRED, order.getOrderStatus());
        assertEquals(FulfillmentState.CANCELLED, order.getFulfillmentStatus());

        verify(orderRepository).findById(orderId);
        verify(listingRepository).findById(1L);
    }

    @Test
    void expireDoesNothingBeforeDeadline(){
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
    void sellerCanStartFulfillment(){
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
    void buyerCannotStartFulfillment(){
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
    void buyerCanCompleteOrder(){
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
    void otherBuyerCannotCompleteOrder(){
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



    private Listing activeListing(long stock) {
        User seller = new User(
                SELLER_ID,
                "seller@example.com",
                "seller",
                "unused-test-hash"
        );

        Product product = new Product();
        product.setId(1L);
        product.setName("World of Warcraft");

        Platform platform = new Platform();
        platform.setId(1L);
        platform.setName("PC");

        Region region = new Region();
        region.setId(1L);
        region.setName("EU");

        Category category = new Category();
        category.setId(1L);
        category.setName("Gold");

        Listing listing = new Listing();
        listing.setId(1L);
        listing.setTitle("Test listing");
        listing.setPrice(new BigDecimal("10.00"));
        listing.setQuantityInStock(stock);
        listing.setMinimumQuantity(1);
        listing.setStatus(ListingStatus.ACTIVE);

        listing.setSeller(seller);
        listing.setProduct(product);
        listing.setPlatform(platform);
        listing.setRegion(region);
        listing.setCategory(category);

        return listing;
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
