package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.OrderNotFoundException;
import com.wick66d.gamix_spring.global_enums.FulfillmentState;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import com.wick66d.gamix_spring.global_enums.Role;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.order.Order;
import com.wick66d.gamix_spring.order.OrderRepository;
import com.wick66d.gamix_spring.order.OrderResponse;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.seller.SellerOnboardingIntegrationTest;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.ListingFixtures;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.platform.PlatformRepository;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import com.wick66d.gamix_spring.store.region.RegionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;


@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
public class PaymentWorkflowIntegrationTest {
    private static final UUID BUYER_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
    private static final UUID SELLER_ID = ListingFixtures.SELLER_ID;

    private static final Instant DELIVERY_TIME = Instant.parse("2026-08-18T10:00:00Z");
    private static final Instant COMPLETION_TIME = Instant.parse("2026-08-18T10:05:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ListingRepository listingRepository;

    @Autowired
    private ProductRepository productRepository;


    @Autowired
    private PlatformRepository platformRepository;

    @Autowired
    private RegionRepository regionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private Listing listing;

    @Autowired
    private SellerOnboardingIntegrationTest.MutableClock testClock;

    private static final Instant NOW =
            Instant.parse("2026-09-30T08:40:00Z");

    @TestConfiguration(proxyBeanMethods = false)
    public static class TestClockConfiguration {
        @Bean
        @Primary
        SellerOnboardingIntegrationTest.MutableClock testClock() {
            return new SellerOnboardingIntegrationTest.MutableClock(NOW, ZoneOffset.UTC);
        }
    }

    @BeforeEach
    void setUp() {
        testClock.setInstant(NOW);

        User seller = saveUser(ListingFixtures.seller(), Role.SELLER);
        saveUser(new User(BUYER_ID, "buyer@gamix.test",
                "test-buyer", "unused-test-hash"), Role.CUSTOMER);

        Product product = ListingFixtures.product();
        Category category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);

        Platform platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        Region region = regionRepository.saveAndFlush(ListingFixtures.region(product));

        listing = listingRepository
                .saveAndFlush(ListingFixtures.activeListing(seller, product, category, platform, region));
    }

    //    Tests
    @Test
    void paidOrderCanBeFulfilledAndCompleted() {

        // Act 1: orderService.buyNow(...)
        OrderResponse createdOrder = orderService.buyNow(BUYER_ID, listing.getId(), 2L);

        // Assert: stock reserved and order pending.

        // Act 2: paymentService.startPayment(...)
        PaymentResponse startedPayment = paymentService.startPayment(createdOrder.id(),
                BUYER_ID, UUID.randomUUID());

        // Assert: payment processing.

        // Act 3: paymentService.captureMockPayment(...)

        PaymentResponse capturedPayment = paymentService.captureMockPayment(startedPayment.providerPaymentId(),
                BUYER_ID);

        Order order = reloadOrder(createdOrder.id());

        assertEquals(PaymentStatus.CAPTURED, order.getPaymentStatus());
        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
        assertEquals(FulfillmentState.AWAITING_SELLER, order.getFulfillmentStatus());

        orderService.startFulfillment(order.getId(), SELLER_ID);

        order = reloadOrder(createdOrder.id());


        assertEquals(
                OrderStatus.IN_FULFILLMENT,
                order.getOrderStatus()
        );
        assertEquals(
                FulfillmentState.IN_PROGRESS,
                order.getFulfillmentStatus()
        );

        orderService.deliverOrder(
                order.getId(),
                SELLER_ID,
                DELIVERY_TIME
        );

        order = reloadOrder(createdOrder.id());

        assertEquals(OrderStatus.DELIVERED, order.getOrderStatus());
        assertEquals(
                FulfillmentState.DELIVERED,
                order.getFulfillmentStatus()
        );
        assertEquals(DELIVERY_TIME, order.getDeliveredAt());

        orderService.confirmDelivery(
                order.getId(),
                BUYER_ID,
                COMPLETION_TIME
        );

        order = reloadOrder(createdOrder.id());

        assertEquals(OrderStatus.COMPLETED, order.getOrderStatus());
        assertEquals(
                FulfillmentState.ACCEPTED,
                order.getFulfillmentStatus()
        );
        assertEquals(COMPLETION_TIME, order.getCompletedAt());
    }

    private User saveUser(User user, Role role) {
        user.setRole(role);
        return userRepository.saveAndFlush(user);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private Order reloadOrder(UUID orderId) {
        flushAndClear();
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found : " + orderId));
    }

}
