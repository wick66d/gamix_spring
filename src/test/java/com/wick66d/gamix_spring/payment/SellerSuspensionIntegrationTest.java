package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.InvalidOrderTransitionException;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.order.*;
import com.wick66d.gamix_spring.seller.SellerProfile;
import com.wick66d.gamix_spring.seller.SellerProfileRepository;
import com.wick66d.gamix_spring.seller.SellerProfileService;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.PauseSource;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.ListingFixtures;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.listing.services.ListingService;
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
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;


@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
class SellerSuspensionIntegrationTest {
    private static final UUID BUYER_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
    private static final UUID OTHER_BUYER_ID = UUID.fromString("40000000-0000-0000-0000-000000000004");
    private static final Instant NOW = Instant.parse("2026-09-30T08:40:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private OrderService orderService;
    @Autowired
    private PaymentService paymentService;
    @Autowired
    private ListingService listingService;
    @Autowired
    private SellerProfileService sellerProfileService;
    @Autowired
    private SellerProfileRepository sellerProfileRepository;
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
    @Autowired
    private MutableClock testClock;

    private Listing activeListing;
    private Listing sellerPausedListing;
    private Listing draftListing;

    @TestConfiguration(proxyBeanMethods = false)
    static class TestClockConfiguration {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW, ZoneOffset.UTC);
        }
    }

    @BeforeEach
    void setUp() {
        testClock.setInstant(NOW);

        User seller = userRepository.saveAndFlush(ListingFixtures.seller());
        userRepository.saveAndFlush(new User(BUYER_ID, "buyer@gamix.test", "test-buyer"));
        userRepository.saveAndFlush(new User(OTHER_BUYER_ID, "buyer2@gamix.test", "test-buyer-2"));

        // isPayable now asks the seller module, so the seller needs a verified profile
        SellerProfile profile = new SellerProfile(seller, NOW);
        profile.submitForReview(NOW);
        profile.verify(NOW);
        sellerProfileRepository.saveAndFlush(profile);

        Product product = ListingFixtures.product();
        Category category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);
        Region region = regionRepository.saveAndFlush(ListingFixtures.region(product));

        // a different platform gives a different offer fingerprint, so three listings may coexist
        Platform pc = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        Platform playstation = platformRepository.saveAndFlush(new Platform("PlayStation", product));
        Platform xbox = platformRepository.saveAndFlush(new Platform("Xbox", product));

        activeListing = listingRepository.saveAndFlush(
                ListingFixtures.activeListing(seller, product, category, pc, region));
        sellerPausedListing = listingRepository.saveAndFlush(
                ListingFixtures.activeListing(seller, product, category, playstation, region));
        draftListing = listingRepository.saveAndFlush(
                ListingFixtures.draftListing(seller, product, category, xbox, region));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
        // suspendProfile is @PreAuthorize("hasRole('ADMIN')")
    void suspensionCancelsUnpaidOrdersButLetsPaymentsInFlightFinish() {
        // Arrange
        OrderResponse unpaid = orderService.buyNow(BUYER_ID, activeListing.getId(), 2L);

        OrderResponse paying = orderService.buyNow(OTHER_BUYER_ID, activeListing.getId(), 1L);
        PaymentResponse payment = paymentService.startPayment(paying.id(), OTHER_BUYER_ID, UUID.randomUUID());

        OrderResponse onPausedListing = orderService.buyNow(BUYER_ID, sellerPausedListing.getId(), 1L);
        listingService.pauseOwnListing(ListingFixtures.SELLER_ID, sellerPausedListing.getId(), "On holiday");

        // Act
        sellerProfileService.suspendProfile(ListingFixtures.SELLER_ID, "Reported stolen keys");
        flushAndClear();

        // the suspension went through, despite the draft and the order mid-payment
        assertFalse(sellerProfileRepository.findById(ListingFixtures.SELLER_ID).orElseThrow().canSell());

        Listing paused = reload(activeListing);
        assertEquals(ListingStatus.PAUSED, paused.getStatus());
        assertEquals(PauseSource.SYSTEM, paused.getLastPauseSource());
        assertEquals(ListingStatus.DRAFT, reload(draftListing).getStatus());

        // the unpaid order is canceled and its 2 units are back; the paying order still holds 1
        assertEquals(OrderStatus.CANCELLED, reloadOrder(unpaid.id()).getOrderStatus());
        assertEquals(OrderStatus.PROCESSING_PAYMENT, reloadOrder(paying.id()).getOrderStatus());
        assertEquals(ListingFixtures.STOCK - 1, paused.getQuantityInStock());
        assertEquals(1, paused.getActiveReservations().size());

        // the payment in flight still captures
        paymentService.captureMockPayment(payment.providerPaymentId(), OTHER_BUYER_ID);
        flushAndClear();
        assertEquals(OrderStatus.CONFIRMED, reloadOrder(paying.id()).getOrderStatus());

        // layer 2: layer 1 skipped the seller-paused listing, so beginPayment refuses.
        // Kept last: the exception marks the test transaction rollback-only.
        assertThrows(InvalidOrderTransitionException.class,
                () -> paymentService.startPayment(onPausedListing.id(), BUYER_ID, UUID.randomUUID()));
    }

    private Order reloadOrder(UUID orderId) {
        return orderRepository.findById(orderId).orElseThrow();
    }

    private Listing reload(Listing listing) {
        return listingRepository.findById(listing.getId()).orElseThrow();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}