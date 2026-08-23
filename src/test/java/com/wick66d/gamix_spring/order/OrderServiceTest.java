package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.SelfPurchaseNotAllowedException;
import com.wick66d.gamix_spring.global_enums.FulfillmentState;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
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
import org.mapstruct.factory.Mappers;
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

    @BeforeEach
    void setUp(){
        OrderMapper orderMapper = Mappers.getMapper(OrderMapper.class);

        orderService = new OrderService(orderRepository, listingRepository, orderMapper);
    }

    @Test
    void buyNowCreatesPendingOrderAndReservesStock(){
//        Arrange
        Listing listing = activeListing(10L);

        when(listingRepository.findById(1L)).thenReturn(Optional.of(listing));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

//        Act
        OrderResponse result = orderService.buyNow(BUYER_ID, 1L, 2L);

//        Assert : order state
        assertEquals(BUYER_ID, result.buyerId());
        assertEquals(OrderStatus.PENDING_PAYMENT, result.orderStatus());
        assertEquals(PaymentStatus.NOT_STARTED, result.paymentStatus());
//        Assert : listing stock
        assertEquals(8L, listing.getQuantityInStock());

//        Assert : immutable item snapshot
        assertEquals(1L, result.orderItem().listingId());
        assertEquals(2L, result.orderItem().quantity());
        assertEquals(new BigDecimal("20.00"), result.orderItem().lineTotal());

//        Assert : repository interactions
        verify(listingRepository).findById(1L);
        verify(orderRepository).save(any(Order.class));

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


    private Listing activeListing(long stock){
        User seller = new User(SELLER_ID, "seller@example.com", "seller", "unused-test-hash");

        Product product = new Product();
        product.setId(10L);
        product.setName("World of Warcraft");

        Platform platform = new Platform();
        platform.setId(20L);
        platform.setName("PC");
        platform.setProduct(product);

        Region region = new Region();
        region.setId(30L);
        region.setName("EU");
        region.setProduct(product);

        Category category = new Category();
        category.setId(40L);
        category.setName("Gold");
        category.setProduct(product);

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
}
