package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.InvalidOrderTransitionException;
import com.wick66d.gamix_spring.exception.OrderNotFoundException;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.order.*;
import com.wick66d.gamix_spring.seller.SellerProfile;
import com.wick66d.gamix_spring.seller.SellerProfileRepository;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.ListingFixtures;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeRepository;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeService;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeStatus;
import com.wick66d.gamix_spring.store.listing.delivery.UploadDeliveryCodesRequest;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
class AutoDeliveryIntegrationTest {
    private static final UUID BUYER_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
    private static final UUID OTHER_BUYER_ID = UUID.fromString("40000000-0000-0000-0000-000000000004");
    private static final Instant NOW = Instant.parse("2026-09-30T08:40:00Z");
    private static final List<String> CODES = List.of("AAAA-1111-BBBB", "CCCC-2222-DDDD", "EEEE-3333-FFFF");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private OrderService orderService;
    @Autowired
    private PaymentService paymentService;
    @Autowired
    private DeliveryCodeService deliveryCodeService;
    @Autowired
    private DeliveryCodeRepository deliveryCodeRepository;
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

    private Long listingId;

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

        SellerProfile profile = new SellerProfile(seller, NOW);
        profile.submitForReview(NOW);
        profile.verify(NOW);
        sellerProfileRepository.saveAndFlush(profile);

        Product product = ListingFixtures.product();
        Category category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);
        Platform platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        Region region = regionRepository.saveAndFlush(ListingFixtures.region(product));

        Listing draft = listingRepository.saveAndFlush(
                ListingFixtures.autoDeliveryDraft(seller, product, category, platform, region));
        listingId = draft.getId();
        deliveryCodeService.publishCodes(ListingFixtures.SELLER_ID, listingId, new UploadDeliveryCodesRequest(CODES));
        ListingFixtures.submitAndApprove(draft);
        listingRepository.saveAndFlush(draft);
    }

    @Test
    void paidAutoDeliveryOrderRevealsItsCodes() {
        UUID orderId = buyAndPay(BUYER_ID, 2L);

        Order paid = orderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.DELIVERED, paid.getOrderStatus());
        assertEquals(NOW, paid.getDeliveredAt());

        DeliveryCodeResponse revealed = orderService.revealDelivery(orderId, BUYER_ID);

        assertEquals(2, revealed.codes().size());
        assertEquals(2, Set.copyOf(revealed.codes()).size());          // two different codes
        assertTrue(CODES.containsAll(revealed.codes()));               // decrypted back to what was uploaded
        assertEquals(NOW, revealed.firstRevealedAt());

        // the third code is still for sale
        assertEquals(1, deliveryCodeRepository.countByListing_IdAndStatus(listingId, DeliveryCodeStatus.AVAILABLE));
        assertEquals(1L, listingRepository.findById(listingId).orElseThrow().getQuantityInStock());
    }

    @Test
    void revealBeforePaymentIsRejected() {
        OrderResponse order = orderService.buyNow(BUYER_ID, listingId, 1L);

        assertThrows(InvalidOrderTransitionException.class,
                () -> orderService.revealDelivery(order.id(), BUYER_ID));
    }

    @Test
    void anotherBuyerCannotRevealTheCodes() {
        UUID orderId = buyAndPay(BUYER_ID, 1L);

        assertThrows(OrderNotFoundException.class,
                () -> orderService.revealDelivery(orderId, OTHER_BUYER_ID));
    }

    private UUID buyAndPay(UUID buyerId, long quantity) {
        OrderResponse order = orderService.buyNow(buyerId, listingId, quantity);
        PaymentResponse payment = paymentService.startPayment(order.id(), buyerId, UUID.randomUUID());
        paymentService.captureMockPayment(payment.providerPaymentId(), buyerId);
        entityManager.flush();
        entityManager.clear();
        return order.id();
    }
}