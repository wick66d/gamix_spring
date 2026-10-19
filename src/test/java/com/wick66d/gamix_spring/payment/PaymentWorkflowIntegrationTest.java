package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.InvalidPaymentTransitionException;
import com.wick66d.gamix_spring.exception.OrderNotFoundException;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.order.*;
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
import com.wick66d.gamix_spring.support.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
public class PaymentWorkflowIntegrationTest {
    private static final UUID BUYER_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
    private static final UUID SELLER_ID = ListingFixtures.SELLER_ID;

    // NOW first: the times below are derived from it
    private static final Instant NOW = Instant.parse("2026-09-30T08:40:00Z");
    private static final Instant DELIVERY_TIME = NOW.plus(Duration.ofHours(2));
    private static final Instant COMPLETION_TIME = NOW.plus(Duration.ofDays(1));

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
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentExpirationJob paymentExpirationJob;

    @Autowired
    private OrderExpirationJob orderExpirationJob;

    @Value("${gamix.payments.timeout:PT30M}")
    private Duration paymentTimeout;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MutableClock testClock;

    private Listing listing;

    @TestConfiguration(proxyBeanMethods = false)
    public static class TestClockConfiguration {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW, ZoneOffset.UTC);
        }
    }

    @BeforeEach
    void setUp() {
        testClock.setInstant(NOW);

        User seller = saveUser(ListingFixtures.seller());
        saveUser(new User(BUYER_ID, "buyer@gamix.test", "test-buyer"));

        Product product = ListingFixtures.product();
        Category category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);

        Platform platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        Region region = regionRepository.saveAndFlush(ListingFixtures.region(product));

        listing = listingRepository
                .saveAndFlush(ListingFixtures.activeListing(seller, product, category, platform, region));
    }

    @Test
    void processingPaymentTimesOutAndOrderReturnsToPendingPayment() {
        OrderResponse createdOrder = orderService.buyNow(BUYER_ID, listing.getId(), 2L);
        PaymentResponse started = paymentService.startPayment(createdOrder.id(), BUYER_ID, UUID.randomUUID());
        Instant deadline = NOW.plus(paymentTimeout);
        Instant afterDeadline = deadline.plusSeconds(1);

        testClock.setInstant(afterDeadline);
        paymentExpirationJob.expireProcessingPayments();

        Payment payment = reloadPayment(started.paymentId());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals(deadline, payment.getExpiresAt());        // the deadline is kept
        assertEquals(afterDeadline, payment.getCompletedAt()); // when it actually ended

        // the order heard about it through PaymentFailedEvent
        assertEquals(OrderStatus.PENDING_PAYMENT, reloadOrder(createdOrder.id()).getOrderStatus());

        // stock stays reserved until the order's own expiry runs
        assertEquals(ListingFixtures.STOCK - 2, reloadListing().getQuantityInStock());
    }

    @Test
    void timedOutPaymentLetsOrderExpireAndReleasesStock() {
        OrderResponse createdOrder = orderService.buyNow(BUYER_ID, listing.getId(), 2L);
        paymentService.startPayment(createdOrder.id(), BUYER_ID, UUID.randomUUID());
        Instant afterPaymentTimeout = NOW.plus(paymentTimeout).plusSeconds(1);

        // guard: this test assumes the payment timeout outlasts the order's deadline
        assertTrue(afterPaymentTimeout.isAfter(createdOrder.expiresAt()));

        testClock.setInstant(afterPaymentTimeout);
        paymentExpirationJob.expireProcessingPayments();
        orderExpirationJob.expirePendingOrders();

        assertEquals(OrderStatus.EXPIRED, reloadOrder(createdOrder.id()).getOrderStatus());

        Listing released = reloadListing();
        assertEquals(ListingFixtures.STOCK, released.getQuantityInStock());
        assertTrue(released.getActiveReservations().isEmpty());
    }

    @Test
    void processingPaymentSurvivesBothJobsBeforeItsDeadline() {
        OrderResponse createdOrder = orderService.buyNow(BUYER_ID, listing.getId(), 2L);
        PaymentResponse started = paymentService.startPayment(createdOrder.id(), BUYER_ID, UUID.randomUUID());

        // past the order's 15 minutes, still inside the payment's 30
        testClock.setInstant(NOW.plus(paymentTimeout).minusSeconds(1));
        paymentExpirationJob.expireProcessingPayments();
        orderExpirationJob.expirePendingOrders();

        assertEquals(PaymentStatus.PROCESSING, reloadPayment(started.paymentId()).getStatus());
        assertEquals(OrderStatus.PROCESSING_PAYMENT, reloadOrder(createdOrder.id()).getOrderStatus());
        assertEquals(ListingFixtures.STOCK - 2, reloadListing().getQuantityInStock());
    }

    @Test
    void captureAfterTimeoutIsRejected() {
        OrderResponse createdOrder = orderService.buyNow(BUYER_ID, listing.getId(), 2L);
        PaymentResponse started = paymentService.startPayment(createdOrder.id(), BUYER_ID, UUID.randomUUID());

        testClock.setInstant(NOW.plus(paymentTimeout).plusSeconds(1));
        paymentExpirationJob.expireProcessingPayments();

        assertThrows(InvalidPaymentTransitionException.class,
                () -> paymentService.captureMockPayment(started.providerPaymentId(), BUYER_ID));

        assertEquals(PaymentStatus.FAILED, reloadPayment(started.paymentId()).getStatus());
        assertEquals(OrderStatus.PENDING_PAYMENT, reloadOrder(createdOrder.id()).getOrderStatus());
    }

    private User saveUser(User user) {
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

    private Payment reloadPayment(UUID paymentId) {
        flushAndClear();
        return paymentRepository.findById(paymentId).orElseThrow();
    }

    private Listing reloadListing() {
        flushAndClear();
        return listingRepository.findById(listing.getId()).orElseThrow();
    }
}