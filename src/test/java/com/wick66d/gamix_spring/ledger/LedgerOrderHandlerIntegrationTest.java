package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.order.OrderCompletedEvent;
import com.wick66d.gamix_spring.order.OrderPaidEvent;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.PaymentMethod;
import com.wick66d.gamix_spring.seller.SellerProfile;
import com.wick66d.gamix_spring.seller.SellerProfileRepository;
import com.wick66d.gamix_spring.shared.Currency;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
public class LedgerOrderHandlerIntegrationTest {
    private static final UUID BUYER_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
    private static final UUID BUYER_ID_2 = UUID.fromString("33000000-0000-0000-0000-000000000033");
    private static final UUID SELLER_ID = ListingFixtures.SELLER_ID;
    private static final Long QUANTITY = 2L;
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");
    @Autowired
    private LedgerAccountRepository accountRepository;
    @Autowired
    private LedgerPostingRepository postingRepository;
    @Autowired
    private LedgerTransferRepository transferRepository;
    @Autowired
    private OrderService orderService;
    private static final Instant NOW = Instant.parse("2026-11-30T14:50:00Z");
    @Autowired
    private MutableClock testClock;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private SellerProfileRepository sellerProfileRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private PlatformRepository platformRepository;
    @Autowired
    private RegionRepository regionRepository;
    @Autowired
    private ListingRepository listingRepository;
    @Autowired
    private ApplicationEventPublisher eventPublisher;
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

        User seller = userRepository.saveAndFlush(ListingFixtures.seller());

        userRepository.saveAndFlush(new User(BUYER_ID, "buyer@gamix.test", "test-buyer"));
        userRepository.saveAndFlush(new User(BUYER_ID_2, "buyer2@gamix.test", "test-buyer-2"));


        SellerProfile profile = new SellerProfile(seller, NOW);
        profile.submitForReview(NOW);
        profile.verify(NOW);
        sellerProfileRepository.saveAndFlush(profile);

        Product product = ListingFixtures.product();
        Category category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);

        Platform platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        Region region = regionRepository.saveAndFlush(ListingFixtures.region(product));

        listing = listingRepository
                .saveAndFlush(ListingFixtures.activeListing(seller, product, category, platform, region));

    }

    @Test
    void completeFlowWithManualCompletion() {
        UUID orderId = deliveredOrder(BUYER_ID);

        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.ORDER_PAID, orderId));
        assertEquals(0, new BigDecimal("-20.00").compareTo(balance(LedgerType.PROVIDER, null)));
        assertEquals(0, new BigDecimal("1.00").compareTo(balance(LedgerType.PLATFORM_PENDING, null)));
        assertEquals(0, new BigDecimal("19.00").compareTo(balance(LedgerType.SELLER_PENDING, SELLER_ID)));

        orderService.completeOrder(orderId, BUYER_ID);

        // -20 + 0 + 19 + 0 + 1 + 0 = 0: every euro is accounted for
        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.ORDER_COMPLETED, orderId));
        assertEquals(0, new BigDecimal("-20.00").compareTo(balance(LedgerType.PROVIDER, null)));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance(LedgerType.SELLER_PENDING, SELLER_ID)));
        assertEquals(0, new BigDecimal("19.00").compareTo(balance(LedgerType.SELLER_AVAILABLE, SELLER_ID)));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance(LedgerType.PLATFORM_PENDING, null)));
        assertEquals(0, new BigDecimal("1.00").compareTo(balance(LedgerType.COMMISSION_REVENUE, null)));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance(LedgerType.BUYER_FEE_REVENUE, null)));
    }

    @Test
    void completeFlowWithAutoCompletion() {
        UUID orderId = deliveredOrder(BUYER_ID);

        testClock.setInstant(NOW.plus(Duration.ofDays(4)));   // past the 72h manual-trade window
        orderService.autoComplete(orderId);

        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.ORDER_COMPLETED, orderId));
        assertEquals(0, new BigDecimal("19.00").compareTo(balance(LedgerType.SELLER_AVAILABLE, SELLER_ID)));
        assertEquals(0, new BigDecimal("1.00").compareTo(balance(LedgerType.COMMISSION_REVENUE, null)));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance(LedgerType.PLATFORM_PENDING, null)));
    }

    @Test
    void twoOrdersSameSeller() {
        UUID first = deliveredOrder(BUYER_ID);
        UUID second = deliveredOrder(BUYER_ID_2);

        orderService.completeOrder(first, BUYER_ID);
        orderService.completeOrder(second, BUYER_ID_2);

        // balance() uses findBy...: two matching rows would make Spring Data throw,
        // so this also proves there is exactly one account per type
        assertEquals(0, new BigDecimal("38.00").compareTo(balance(LedgerType.SELLER_AVAILABLE, SELLER_ID)));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance(LedgerType.SELLER_PENDING, SELLER_ID)));
        assertEquals(0, new BigDecimal("2.00").compareTo(balance(LedgerType.COMMISSION_REVENUE, null)));
    }

    @Test
    void paidPublishedTwice() {
        UUID orderId = deliveredOrder(BUYER_ID);

        eventPublisher.publishEvent(new OrderPaidEvent(orderId, SELLER_ID, PaymentMethod.EXTERNAL, Currency.EUR,
                new BigDecimal("20.00"), new BigDecimal("19.00"), new BigDecimal("1.00"), new BigDecimal("0.00")));

        assertEquals(1, postingRepository.countByReferenceId(orderId));
        assertEquals(0, new BigDecimal("19.00").compareTo(balance(LedgerType.SELLER_PENDING, SELLER_ID)));
        assertEquals(0, new BigDecimal("1.00").compareTo(balance(LedgerType.PLATFORM_PENDING, null)));
    }

    @Test
    void completionPublishedTwice() {
        UUID orderId = deliveredOrder(BUYER_ID);
        orderService.completeOrder(orderId, BUYER_ID);

        eventPublisher.publishEvent(new OrderCompletedEvent(orderId, SELLER_ID, Currency.EUR,
                new BigDecimal("20.00"), new BigDecimal("19.00"), new BigDecimal("1.00"), new BigDecimal("0.00")));

        assertEquals(2, postingRepository.countByReferenceId(orderId));   // one PAID, one COMPLETED
        assertEquals(0, new BigDecimal("19.00").compareTo(balance(LedgerType.SELLER_AVAILABLE, SELLER_ID)));
        assertEquals(0, new BigDecimal("1.00").compareTo(balance(LedgerType.COMMISSION_REVENUE, null)));
    }

    @Test
    void completionWithDifferentAmounts() {
        UUID orderId = deliveredOrder(BUYER_ID);
        orderService.completeOrder(orderId, BUYER_ID);

        assertThrows(IllegalStateException.class, () -> eventPublisher.publishEvent(new OrderCompletedEvent(orderId, SELLER_ID, Currency.EUR,
                new BigDecimal("20.00"), new BigDecimal("18.00"), new BigDecimal("2.00"), new BigDecimal("0.00"))));
        // no queries after this: the exception marked the test's transaction rollback-only
    }

    private UUID deliveredOrder(UUID buyerId) {
        UUID orderId = orderService.buyNow(buyerId, listing.getId(), QUANTITY).id();
        orderService.beginPayment(orderId, buyerId, PaymentMethod.EXTERNAL);
        orderService.markPaymentCaptured(orderId);   // the real OrderPaidEvent
        orderService.startFulfillment(orderId, SELLER_ID);
        orderService.deliverOrder(orderId, SELLER_ID);
        return orderId;
    }

    private BigDecimal balance(LedgerType type, UUID ownerId) {
        LedgerAccount account = accountRepository.findByTypeAndOwnerIdAndCurrency(type, ownerId, Currency.EUR).orElseThrow();
        return transferRepository.balanceOf(account);
    }
}