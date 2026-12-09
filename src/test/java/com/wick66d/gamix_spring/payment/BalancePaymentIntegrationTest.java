package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.InsufficientBalanceException;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.ledger.*;
import com.wick66d.gamix_spring.order.*;
import com.wick66d.gamix_spring.seller.SellerProfile;
import com.wick66d.gamix_spring.seller.SellerProfileRepository;
import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.MarketType;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
class BalancePaymentIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private PaymentService paymentService;
    @Autowired
    private OrderService orderService;
    @Autowired
    private OrderRepository orderRepository;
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
    private LedgerAccountRepository accountRepository;
    @Autowired
    private LedgerTransferRepository transferRepository;
    @Autowired
    private LedgerPostingRepository postingRepository;
    @Autowired
    private ApplicationEventPublisher events;

    @Test
    void balancePaymentMovesFundsThroughClearingAndConfirmsOrder() {
        User buyerA = createVerifiedSeller();
        User sellerB = createVerifiedSeller();
        Listing listing = createActiveListingFor(sellerB); // 10.00 EUR, CURRENCY (5% commission)

        giveAvailableBalance(buyerA.getId(), new BigDecimal("29.00"));
        BigDecimal providerBefore = balance(LedgerType.PROVIDER, null);
        BigDecimal platformPendingBefore = balance(LedgerType.PLATFORM_PENDING, null);

        UUID orderId = orderService.buyNow(buyerA.getId(), listing.getId(), 2L).id(); // lineTotal = 20.00
        PaymentResponse response = paymentService.startPaymentWithBalance(orderId, buyerA.getId(), UUID.randomUUID());

        assertEquals(PaymentStatus.CAPTURED, response.status());
        assertTrue(response.providerPaymentId().startsWith("balance_"));

        Order order = orderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.CONFIRMED, order.getOrderStatus());
        assertEquals(PaymentMethod.BALANCE, order.getPaymentMethod());
        assertEquals(0, BigDecimal.ZERO.compareTo(order.getBuyerFee()));

        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.BALANCE_PAYMENT, orderId));
        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.ORDER_PAID, orderId));

        assertEquals(0, new BigDecimal("9.00").compareTo(balance(LedgerType.SELLER_AVAILABLE, buyerA.getId())));
        assertEquals(0, new BigDecimal("19.00").compareTo(balance(LedgerType.SELLER_PENDING, sellerB.getId())));
        assertEquals(0, platformPendingBefore.add(new BigDecimal("1.00")).compareTo(balance(LedgerType.PLATFORM_PENDING, null)));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance(LedgerType.BALANCE_CLEARING, null)));
        assertEquals(0, providerBefore.compareTo(balance(LedgerType.PROVIDER, null)));
    }

    @Test
    void insufficientBalanceRollsOrderBackToPendingAndBuyerCanPayByCard() {
        User buyerA = createVerifiedSeller();
        User sellerB = createVerifiedSeller();
        Listing listing = createActiveListingFor(sellerB);

        giveAvailableBalance(buyerA.getId(), new BigDecimal("5.00"));

        UUID orderId = orderService.buyNow(buyerA.getId(), listing.getId(), 2L).id(); // needs 20.00

        assertThrows(InsufficientBalanceException.class,
                () -> paymentService.startPaymentWithBalance(orderId, buyerA.getId(), UUID.randomUUID()));

        Order afterFailedBalance = orderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.PENDING_PAYMENT, afterFailedBalance.getOrderStatus());
        assertNull(afterFailedBalance.getPaymentMethod());
        assertEquals(0, new BigDecimal("5.00").compareTo(balance(LedgerType.SELLER_AVAILABLE, buyerA.getId())));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance(LedgerType.BALANCE_CLEARING, null)));
        assertFalse(postingRepository.existsByTypeAndReferenceId(PostingType.BALANCE_PAYMENT, orderId));

        // Buyer can still pay the exact same order using external card checkout
        PaymentResponse cardPayment = paymentService.startPayment(orderId, buyerA.getId(), UUID.randomUUID());
        paymentService.captureMockPayment(cardPayment.providerPaymentId(), buyerA.getId());

        Order afterCard = orderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.CONFIRMED, afterCard.getOrderStatus());
        assertEquals(PaymentMethod.EXTERNAL, afterCard.getPaymentMethod());
    }

    private User createVerifiedSeller() {
        UUID id = UUID.randomUUID();
        User user = userRepository.saveAndFlush(new User(id, id + "@gamix.test", "user-" + id));
        SellerProfile profile = new SellerProfile(user, NOW);
        profile.submitForReview(NOW);
        profile.verify(NOW);
        sellerProfileRepository.saveAndFlush(profile);
        return user;
    }

    private Listing createActiveListingFor(User seller) {
        Product product = new Product("Game-" + UUID.randomUUID(), MarketType.INGAME, List.of("tag-" + UUID.randomUUID()));
        Category category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);
        Platform platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        Region region = regionRepository.saveAndFlush(ListingFixtures.region(product));
        return listingRepository.saveAndFlush(ListingFixtures.activeListing(seller, product, category, platform, region));
    }

    private void giveAvailableBalance(UUID sellerId, BigDecimal sellerNet) {
        UUID orderId = UUID.randomUUID();
        BigDecimal commission = new BigDecimal("1.00");
        BigDecimal total = sellerNet.add(commission);
        events.publishEvent(new OrderPaidEvent(orderId, sellerId, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                total, sellerNet, commission, BigDecimal.ZERO));
        events.publishEvent(new OrderCompletedEvent(orderId, sellerId, Currency.DEFAULT,
                total, sellerNet, commission, BigDecimal.ZERO));
    }

    private BigDecimal balance(LedgerType type, UUID ownerId) {
        LedgerAccount account = accountRepository
                .findByTypeAndOwnerIdAndCurrency(type, ownerId, Currency.DEFAULT)
                .orElseThrow();
        return transferRepository.balanceOf(account);
    }
}