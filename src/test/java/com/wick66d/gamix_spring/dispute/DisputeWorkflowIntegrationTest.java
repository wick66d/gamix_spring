package com.wick66d.gamix_spring.dispute;

import com.jayway.jsonpath.JsonPath;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.ledger.LedgerAccountRepository;
import com.wick66d.gamix_spring.ledger.LedgerTransferRepository;
import com.wick66d.gamix_spring.ledger.LedgerType;
import com.wick66d.gamix_spring.order.OrderCompletedEvent;
import com.wick66d.gamix_spring.order.OrderPaidEvent;
import com.wick66d.gamix_spring.order.PaymentMethod;
import com.wick66d.gamix_spring.payment.OrderAcceptByExpirationJob;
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
import com.wick66d.gamix_spring.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Every refund path from ADR-013 and ADR-014, through HTTP and down to the ledger. Each step commits, because some
 * of these tests are about what a rejected step leaves behind.
 */
@Testcontainers
@ActiveProfiles("test")
@AutoConfigureMockMvc
// the tests run the jobs by hand, so the schedule must not run them too
@SpringBootTest(properties = {
        "gamix.disputes.deadline-scan-ms=86400000",
        "gamix.orders.accept-by-scan-ms=86400000",
        "gamix.orders.auto-complete-scan-ms=86400000",
        "gamix.orders.expiration-scan-ms=86400000",
        "gamix.payment.expiration-scan-ms=86400000"
})
class DisputeWorkflowIntegrationTest {
    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");

    // 2 x 10.00 in the CURRENCY category: 5% commission, no buyer fee
    private static final BigDecimal TOTAL = new BigDecimal("20.00");
    private static final BigDecimal SELLER_NET = new BigDecimal("19.00");
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MutableClock testClock;
    @Autowired
    private OrderAcceptByExpirationJob acceptByJob;
    @Autowired
    private DisputeDeadlineJob disputeDeadlineJob;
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
    private ApplicationEventPublisher events;

    @TestConfiguration(proxyBeanMethods = false)
    static class TestClockConfiguration {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW, ZoneOffset.UTC);
        }
    }

    private User buyer;
    private User seller;
    private User admin;
    private Listing listing;

    @BeforeEach
    void setUp() {
        testClock.setInstant(NOW);
        buyer = createUser();
        admin = createUser();
        seller = createVerifiedSeller();
        listing = createActiveListingFor(seller);
    }

    // A. The buyer wins, card payment

    @Test
    void buyerWinsAContestedDisputeAndGetsTheMoneyBack() throws Exception {
        UUID orderId = orderInFulfillment();

        String dispute = openDispute(orderId, "OTHER").andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.sellerResponseDeadline").value(NOW.plus(Duration.ofHours(48)).toString()))
                .andReturn().getResponse().getContentAsString();
        String disputeId = JsonPath.read(dispute, "$.id");
        expectOrderStatus(orderId, "DISPUTED");

        call(as(seller), post("/orders/{id}/fulfillment/deliver", orderId)).andExpect(status().isConflict());

        call(as(seller), post("/seller/disputes/{id}/contest", disputeId), """
                {"response": "I traded it yesterday"}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SELLER_CONTESTED"));

        call(asAdmin(), get("/admin/disputes")).andExpect(jsonPath("$.content[*].id").value(hasItem(disputeId)));
        call(asAdmin(), post("/admin/disputes/{id}/resolve-for-buyer", disputeId), """
                {"note": "No proof of the trade"}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED_BUYER"));

        // the money only moves once the provider confirms
        expectOrderStatus(orderId, "REFUND_PENDING");
        assertMoney(SELLER_NET, balance(LedgerType.SELLER_PENDING, seller));

        providerConfirmsRefundOf(orderId).andExpect(jsonPath("$.refundStatus").value("COMPLETED"));

        expectOrderStatus(orderId, "REFUNDED");
        assertMoney(ZERO, balance(LedgerType.SELLER_PENDING, seller));
        assertMoney(ZERO, balance(LedgerType.SELLER_AVAILABLE, seller));

        // the provider repeats itself: nothing moves again
        providerConfirmsRefundOf(orderId).andExpect(status().isOk());
        assertMoney(ZERO, balance(LedgerType.SELLER_PENDING, seller));

        call(asAdmin(), get("/admin/orders/{id}", orderId))
                .andExpect(jsonPath("$.statusHistory[*].toStatus").value(contains("PENDING_PAYMENT", "PROCESSING_PAYMENT",
                        "CONFIRMED", "IN_FULFILLMENT", "DISPUTED", "REFUND_PENDING", "REFUNDED")))
                .andExpect(jsonPath("$.statusHistory[*].actorType").value(contains("BUYER", "BUYER",
                        "SYSTEM", "SELLER", "BUYER", "ADMIN", "SYSTEM")));
    }

    // B. The buyer paid with their balance

    @Test
    void balanceOrderIsRefundedAtOnceWhenTheSellerAccepts() throws Exception {
        buyer = createVerifiedSeller();
        giveAvailableBalance(buyer, new BigDecimal("50.00"));
        UUID orderId = buyNow();
        call(as(buyer), post("/payments/orders/{id}/balance", orderId).header("Idempotency-Key", UUID.randomUUID()))
                .andExpect(status().isOk());
        assertMoney(new BigDecimal("30.00"), balance(LedgerType.SELLER_AVAILABLE, buyer));
        call(as(seller), post("/orders/{id}/fulfillment/start", orderId)).andExpect(status().isOk());

        String disputeId = openedDispute(orderId, "OTHER");
        call(as(seller), post("/seller/disputes/{id}/accept", disputeId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED_BUYER"));

        expectOrderStatus(orderId, "REFUNDED");
        assertMoney(new BigDecimal("50.00"), balance(LedgerType.SELLER_AVAILABLE, buyer));
        assertMoney(ZERO, balance(LedgerType.SELLER_PENDING, seller));
    }

    // C. The seller wins

    @Test
    void sellerWhoWinsTheDisputeGetsPaid() throws Exception {
        UUID orderId = deliveredOrder();
        String disputeId = contestedDispute(orderId);
        assertMoney(ZERO, balance(LedgerType.SELLER_AVAILABLE, seller));

        call(asAdmin(), post("/admin/disputes/{id}/resolve-for-seller", disputeId), """
                {"note": "The trade is on the screenshot"}""").andExpect(status().isOk());

        expectOrderStatus(orderId, "COMPLETED");
        assertMoney(ZERO, balance(LedgerType.SELLER_PENDING, seller));
        assertMoney(SELLER_NET, balance(LedgerType.SELLER_AVAILABLE, seller));

        // decided once, and a completed order can't be disputed again
        call(asAdmin(), post("/admin/disputes/{id}/resolve-for-buyer", disputeId), """
                {"note": "Changed my mind"}""").andExpect(status().isConflict());
        openDispute(orderId, "OTHER").andExpect(status().isConflict());
    }

    @Test
    void sellerWhoWinsBeforeDeliveringIsPaidOnlyAfterDelivering() throws Exception {
        UUID orderId = orderInFulfillment();
        Instant decidedAt = NOW.plus(Duration.ofHours(1));
        testClock.setInstant(decidedAt);

        sellerWins(openedDispute(orderId, "OTHER"));

        assertMoney(SELLER_NET, balance(LedgerType.SELLER_PENDING, seller));
        assertMoney(ZERO, balance(LedgerType.SELLER_AVAILABLE, seller));
        call(as(buyer), get("/orders/{id}", orderId))
                .andExpect(jsonPath("$.orderStatus").value("IN_FULFILLMENT"))
                .andExpect(jsonPath("$.deliverBy").value(decidedAt.plus(Duration.ofHours(12)).toString()));

        call(as(seller), post("/orders/{id}/fulfillment/deliver", orderId)).andExpect(status().isNoContent());
        call(as(buyer), post("/orders/{id}/delivery/confirm", orderId)).andExpect(status().isNoContent());

        expectOrderStatus(orderId, "COMPLETED");
        assertMoney(SELLER_NET, balance(LedgerType.SELLER_AVAILABLE, seller));
    }

    @Test
    void buyerCanDisputeAgainWhenTheSellerWonButNeverDelivers() throws Exception {
        UUID orderId = orderInFulfillment();
        sellerWins(openedDispute(orderId, "OTHER"));

        testClock.setInstant(NOW.plus(Duration.ofHours(12)));
        String secondDispute = openedDispute(orderId, "LATE_DELIVERY");
        call(as(buyer), get("/orders/{id}/dispute", orderId)).andExpect(jsonPath("$.id").value(secondDispute));

        call(as(seller), post("/seller/disputes/{id}/accept", secondDispute)).andExpect(status().isOk());
        providerConfirmsRefundOf(orderId);

        expectOrderStatus(orderId, "REFUNDED");
        assertMoney(ZERO, balance(LedgerType.SELLER_PENDING, seller));
        assertMoney(ZERO, balance(LedgerType.SELLER_AVAILABLE, seller));
    }

    // D. The seller never starts

    @Test
    void orderTheSellerNeverStartedIsRefundedByTheJob() throws Exception {
        UUID orderId = paidOrder();
        openDispute(orderId, "NOT_RECEIVED").andExpect(status().isConflict());   // not needed, and must not stop the job

        testClock.setInstant(NOW.plus(Duration.ofHours(24)).minusSeconds(1));
        acceptByJob.expireAcceptByOrders();
        expectOrderStatus(orderId, "CONFIRMED");

        testClock.setInstant(NOW.plus(Duration.ofHours(24)));
        acceptByJob.expireAcceptByOrders();
        acceptByJob.expireAcceptByOrders();
        expectOrderStatus(orderId, "REFUND_PENDING");
        call(as(buyer), get("/refunds/orders/{id}", orderId)).andExpect(jsonPath("$.length()").value(1));

        providerConfirmsRefundOf(orderId);
        expectOrderStatus(orderId, "REFUNDED");
        assertMoney(ZERO, balance(LedgerType.SELLER_PENDING, seller));
    }

    // E. Chargeback after the seller was paid

    @Test
    void adminRefundsACompletedOrderAndTheSellerOwesTheMoney() throws Exception {
        UUID orderId = deliveredOrder();
        call(as(buyer), post("/orders/{id}/delivery/confirm", orderId)).andExpect(status().isNoContent());
        assertMoney(SELLER_NET, balance(LedgerType.SELLER_AVAILABLE, seller));
        call(as(seller), post("/payout/start").header("Idempotency-Key", UUID.randomUUID()), """
                {"amount": 19.00}""").andExpect(status().isOk());
        assertMoney(ZERO, balance(LedgerType.SELLER_AVAILABLE, seller));

        call(asAdmin(), post("/admin/refunds/orders/{id}", orderId).header("Idempotency-Key", UUID.randomUUID()), """
                {"reason": "Bank chargeback"}""").andExpect(status().isOk());
        providerConfirmsRefundOf(orderId);

        expectOrderStatus(orderId, "REFUNDED");
        assertMoney(SELLER_NET.negate(), balance(LedgerType.SELLER_AVAILABLE, seller));
    }

    @Test
    void adminCannotRefundAnOrderThatIsStillInDispute() throws Exception {
        UUID orderId = deliveredOrder();
        openedDispute(orderId, "NOT_AS_DESCRIBED");

        call(asAdmin(), post("/admin/refunds/orders/{id}", orderId).header("Idempotency-Key", UUID.randomUUID()), """
                {"reason": "Shortcut"}""").andExpect(status().isConflict());

        expectOrderStatus(orderId, "DISPUTED");
        call(as(buyer), get("/refunds/orders/{id}", orderId)).andExpect(jsonPath("$.length()").value(0));
    }

    // The provider refuses

    @Test
    void failedRefundWaitsForAnAdminToRetryIt() throws Exception {
        UUID orderId = deliveredOrder();
        call(as(seller), post("/seller/disputes/{id}/accept", openedDispute(orderId, "NOT_AS_DESCRIBED"))).andExpect(status().isOk());

        call(as(buyer), post("/refunds/mock/{id}/fail", latestRefundOf(orderId)), """
                {"reason": "Card expired"}""").andExpect(jsonPath("$.refundStatus").value("FAILED"));

        expectOrderStatus(orderId, "REFUND_PENDING");
        assertMoney(SELLER_NET, balance(LedgerType.SELLER_PENDING, seller));
        call(asAdmin(), get("/admin/refunds/failed").param("size", "100"))
                .andExpect(jsonPath("$.content[*].orderId").value(hasItem(orderId.toString())));

        testClock.setInstant(NOW.plusSeconds(60));
        call(asAdmin(), post("/admin/refunds/orders/{id}/retry", orderId).header("Idempotency-Key", UUID.randomUUID()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.refundStatus").value("IN_PROGRESS"));
        call(asAdmin(), post("/admin/refunds/orders/{id}/retry", orderId).header("Idempotency-Key", UUID.randomUUID()))
                .andExpect(status().isConflict());
        call(asAdmin(), get("/admin/refunds/failed").param("size", "100"))
                .andExpect(jsonPath("$.content[*].orderId").value(not(hasItem(orderId.toString()))));

        providerConfirmsRefundOf(orderId);
        expectOrderStatus(orderId, "REFUNDED");
        assertMoney(ZERO, balance(LedgerType.SELLER_PENDING, seller));
    }

    // Deadlines

    @Test
    void sellerWhoIgnoresADisputeLosesIt() throws Exception {
        UUID orderId = deliveredOrder();
        String disputeId = openedDispute(orderId, "NOT_AS_DESCRIBED");
        Instant deadline = NOW.plus(Duration.ofHours(48));

        testClock.setInstant(deadline.minusSeconds(1));
        disputeDeadlineJob.closeUnansweredDisputes();
        expectOrderStatus(orderId, "DISPUTED");

        testClock.setInstant(deadline);
        call(as(seller), post("/seller/disputes/{id}/contest", disputeId), """
                {"response": "Sorry, I was away"}""").andExpect(status().isConflict());
        disputeDeadlineJob.closeUnansweredDisputes();

        expectOrderStatus(orderId, "REFUND_PENDING");
        call(as(buyer), get("/orders/{id}/dispute", orderId))
                .andExpect(jsonPath("$.status").value("RESOLVED_BUYER"))
                .andExpect(jsonPath("$.resolutionNote").value("Seller did not answer in time"));
    }

    @Test
    void beingLateIsOnlyAReasonOnceDeliverByHasPassed() throws Exception {
        UUID orderId = orderInFulfillment();
        Instant deliverBy = NOW.plus(Duration.ofHours(12));   // CURRENCY window

        testClock.setInstant(deliverBy.minusSeconds(1));
        openDispute(orderId, "LATE_DELIVERY").andExpect(status().isBadRequest());
        openDispute(orderId, "NOT_RECEIVED").andExpect(status().isBadRequest());

        // the rejected dispute left the order exactly as it was
        call(as(buyer), get("/orders/{id}", orderId))
                .andExpect(jsonPath("$.orderStatus").value("IN_FULFILLMENT"))
                .andExpect(jsonPath("$.deliverBy").value(deliverBy.toString()))
                .andExpect(jsonPath("$.disputedAt").doesNotExist());
        call(as(buyer), get("/orders/{id}/dispute", orderId)).andExpect(status().isNotFound());

        testClock.setInstant(deliverBy);
        openDispute(orderId, "LATE_DELIVERY").andExpect(status().isCreated());
        expectOrderStatus(orderId, "DISPUTED");
    }

    // ADR-005: suspension must not trap the buyer's money

    @Test
    void suspendedSellersOrderCanStillBeRefunded() throws Exception {
        UUID orderId = deliveredOrder();
        String disputeId = openedDispute(orderId, "NOT_AS_DESCRIBED");
        call(asAdmin(), post("/admin/seller/{id}/suspend", seller.getId()).contentType(MediaType.TEXT_PLAIN).content("Fraud"))
                .andExpect(status().isOk());

        call(as(seller), post("/seller/disputes/{id}/accept", disputeId)).andExpect(status().isOk());
        providerConfirmsRefundOf(orderId);

        expectOrderStatus(orderId, "REFUNDED");
    }

    @Test
    void sellerFindsTheirSalesByStatus() throws Exception {
        UUID orderId = orderInFulfillment();

        call(as(seller), get("/orders/my-sales").param("status", "IN_FULFILLMENT"))
                .andExpect(jsonPath("$.content[0].id").value(orderId.toString()))
                .andExpect(jsonPath("$.content[0].deliverBy").value(NOW.plus(Duration.ofHours(12)).toString()))
                .andExpect(jsonPath("$.content[0].orderItem.listingType").value("INGAMEMANUALTRADE"));

        openedDispute(orderId, "OTHER");
        call(as(seller), get("/orders/my-sales").param("status", "IN_FULFILLMENT")).andExpect(jsonPath("$.content").isEmpty());
        call(as(seller), get("/orders/my-sales").param("status", "DISPUTED"))
                .andExpect(jsonPath("$.content[0].id").value(orderId.toString()));
        call(as(seller), get("/orders/my-sales")).andExpect(jsonPath("$.content").isEmpty());   // COMPLETED by default
    }

    // Who may do what

    @Test
    void strangersCannotTouchADisputeOrItsRefund() throws Exception {
        User stranger = createVerifiedSeller();
        UUID orderId = deliveredOrder();
        call(as(stranger), post("/orders/{id}/dispute", orderId), """
                {"reason": "OTHER", "evidence": "Not my order"}""").andExpect(status().isNotFound());

        String disputeId = openedDispute(orderId, "NOT_AS_DESCRIBED");
        call(as(stranger), get("/orders/{id}/dispute", orderId)).andExpect(status().isNotFound());
        call(as(stranger), post("/seller/disputes/{id}/accept", disputeId)).andExpect(status().isNotFound());
        call(as(buyer), post("/seller/disputes/{id}/accept", disputeId)).andExpect(status().isNotFound());
        call(as(seller), get("/orders/{id}/dispute", orderId)).andExpect(status().isOk());
        call(as(seller), get("/seller/disputes")).andExpect(jsonPath("$.content[0].id").value(disputeId));

        call(as(seller), post("/seller/disputes/{id}/accept", disputeId)).andExpect(status().isOk());
        call(as(stranger), get("/refunds/orders/{id}", orderId)).andExpect(status().isNotFound());
        call(as(stranger), post("/refunds/mock/{id}/succeed", latestRefundOf(orderId))).andExpect(status().isUnauthorized());
        call(as(buyer), get("/admin/orders/{id}", orderId)).andExpect(status().isForbidden());

        expectOrderStatus(orderId, "REFUND_PENDING");
    }

    // Steps

    private UUID buyNow() throws Exception {
        String order = call(as(buyer), post("/orders/buy-now"), """
                {"listingId": %d, "quantity": 2}""".formatted(listing.getId()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertMoney(TOTAL, new BigDecimal(JsonPath.read(order, "$.totalAmount").toString()));
        return UUID.fromString(JsonPath.read(order, "$.id"));
    }

    private UUID paidOrder() throws Exception {
        UUID orderId = buyNow();
        String payment = call(as(buyer), post("/payments/orders/{id}", orderId).header("Idempotency-Key", UUID.randomUUID()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String providerPaymentId = JsonPath.read(payment, "$.providerPaymentId");
        call(as(buyer), post("/payments/mock/checkout/{id}/succeed", providerPaymentId)).andExpect(status().isOk());
        expectOrderStatus(orderId, "CONFIRMED");
        return orderId;
    }

    private UUID orderInFulfillment() throws Exception {
        UUID orderId = paidOrder();
        call(as(seller), post("/orders/{id}/fulfillment/start", orderId)).andExpect(status().isOk());
        return orderId;
    }

    private UUID deliveredOrder() throws Exception {
        UUID orderId = orderInFulfillment();
        call(as(seller), post("/orders/{id}/fulfillment/deliver", orderId)).andExpect(status().isNoContent());
        return orderId;
    }

    private ResultActions openDispute(UUID orderId, String reason) throws Exception {
        return call(as(buyer), post("/orders/{id}/dispute", orderId), """
                {"reason": "%s", "evidence": "Something is wrong with this order"}""".formatted(reason));
    }

    private String openedDispute(UUID orderId, String reason) throws Exception {
        String dispute = openDispute(orderId, reason).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(dispute, "$.id");
    }

    private String contestedDispute(UUID orderId) throws Exception {
        String disputeId = openedDispute(orderId, "NOT_AS_DESCRIBED");
        call(as(seller), post("/seller/disputes/{id}/contest", disputeId), """
                {"response": "It is exactly what I sold"}""").andExpect(status().isOk());
        return disputeId;
    }

    private void sellerWins(String disputeId) throws Exception {
        call(as(seller), post("/seller/disputes/{id}/contest", disputeId), """
                {"response": "I still have time"}""").andExpect(status().isOk());
        call(asAdmin(), post("/admin/disputes/{id}/resolve-for-seller", disputeId), """
                {"note": "The seller still has time"}""").andExpect(status().isOk());
    }

    private String latestRefundOf(UUID orderId) throws Exception {
        String refunds = call(as(buyer), get("/refunds/orders/{id}", orderId)).andReturn().getResponse().getContentAsString();
        return JsonPath.read(refunds, "$[0].providerRefundId");
    }

    private ResultActions providerConfirmsRefundOf(UUID orderId) throws Exception {
        return call(as(buyer), post("/refunds/mock/{id}/succeed", latestRefundOf(orderId))).andExpect(status().isOk());
    }

    private void expectOrderStatus(UUID orderId, String expected) throws Exception {
        call(as(buyer), get("/orders/{id}", orderId)).andExpect(jsonPath("$.orderStatus").value(expected));
    }

    // Helpers

    private ResultActions call(RequestPostProcessor who,
                               MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(who).with(csrf()));
    }

    private ResultActions call(RequestPostProcessor who,
                               MockHttpServletRequestBuilder request, String json) throws Exception {
        return call(who, request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static RequestPostProcessor as(User user) {
        return jwt().jwt(builder -> builder.subject(user.getId().toString())).authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private RequestPostProcessor asAdmin() {
        return jwt().jwt(builder -> builder.subject(admin.getId().toString())).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private User createUser() {
        UUID id = UUID.randomUUID();
        return userRepository.saveAndFlush(new User(id, id + "@gamix.test", "user-" + id));
    }

    private User createVerifiedSeller() {
        User user = createUser();
        SellerProfile profile = new SellerProfile(user, NOW);
        profile.submitForReview(NOW);
        profile.verify(NOW);
        sellerProfileRepository.saveAndFlush(profile);
        return user;
    }

    private Listing createActiveListingFor(User owner) {
        Product product = new Product("Game-" + UUID.randomUUID(), MarketType.INGAME, List.of("tag"));
        Category category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);
        Platform platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        Region region = regionRepository.saveAndFlush(ListingFixtures.region(product));
        return listingRepository.saveAndFlush(ListingFixtures.activeListing(owner, product, category, platform, region));
    }

    private void giveAvailableBalance(User user, BigDecimal amount) {
        UUID orderId = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(orderId, user.getId(), PaymentMethod.EXTERNAL, Currency.DEFAULT, amount, amount, ZERO, ZERO));
        events.publishEvent(new OrderCompletedEvent(orderId, user.getId(), Currency.DEFAULT, amount, amount, ZERO, ZERO));
    }

    private BigDecimal balance(LedgerType type, User owner) {
        return accountRepository.findByTypeAndOwnerIdAndCurrency(type, owner.getId(), Currency.DEFAULT)
                .map(transferRepository::balanceOf)
                .orElse(ZERO);
    }

    private static void assertMoney(BigDecimal expected, BigDecimal actual) {
        assertEquals(0, expected.compareTo(actual), () -> "expected " + expected + " but was " + actual);
    }
}
