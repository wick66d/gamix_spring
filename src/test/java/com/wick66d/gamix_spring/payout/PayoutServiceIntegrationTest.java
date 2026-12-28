package com.wick66d.gamix_spring.payout;

import com.wick66d.gamix_spring.exception.InsufficientBalanceException;
import com.wick66d.gamix_spring.order.OrderCompletedEvent;
import com.wick66d.gamix_spring.order.OrderPaidEvent;
import com.wick66d.gamix_spring.order.PaymentMethod;
import com.wick66d.gamix_spring.seller.SellerProfileService;
import com.wick66d.gamix_spring.shared.Currency;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
class PayoutServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private PayoutService payoutService;

    @Autowired
    private PayoutRepository payoutRepository;

    @MockitoBean
    private SellerProfileService sellerProfileService;

    @Autowired
    private ApplicationEventPublisher events;

    @Test
    void startAndCapturePayoutPersistsCompletedPayoutAndDeductsBalance() {
        UUID sellerId = giveSellerAvailableBalance(new BigDecimal("29.00"));
        UUID idempotencyKey = UUID.randomUUID();

        PayoutResponse started = payoutService.startPayout(sellerId, new BigDecimal("20.00"), idempotencyKey);

        assertNotNull(started.id());
        assertEquals(PayoutStatus.IN_PROGRESS, started.status());
        assertNotNull(started.providerPayoutId());

        PayoutResponse completed = payoutService.captureMockPayout(started.providerPayoutId(), sellerId);

        assertEquals(PayoutStatus.COMPLETED, completed.status());
        Payout saved = payoutRepository.findById(started.id()).orElseThrow();
        assertEquals(PayoutStatus.COMPLETED, saved.getStatus());
        assertNotNull(saved.getCompletedAt());

        // Only 9.00 remains available, so requesting 10.00 must fail
        assertThrows(InsufficientBalanceException.class,
                () -> payoutService.startPayout(sellerId, new BigDecimal("10.00"), UUID.randomUUID()));
    }

    @Test
    void startAndFailPayoutReleasesHeldBalance() {
        UUID sellerId = giveSellerAvailableBalance(new BigDecimal("29.00"));

        PayoutResponse started = payoutService.startPayout(sellerId, new BigDecimal("25.00"), UUID.randomUUID());
        PayoutResponse failed = payoutService.failMockPayout(started.providerPayoutId(), sellerId, "Bank rejected");

        assertEquals(PayoutStatus.FAILED, failed.status());
        Payout saved = payoutRepository.findById(started.id()).orElseThrow();
        assertEquals(PayoutStatus.FAILED, saved.getStatus());
        assertEquals("Bank rejected", saved.getFailureReason());

        // Funds were released back to SELLER_AVAILABLE, so withdrawing 25.00 again succeeds
        PayoutResponse retry = payoutService.startPayout(sellerId, new BigDecimal("25.00"), UUID.randomUUID());
        assertEquals(PayoutStatus.IN_PROGRESS, retry.status());
    }

    @Test
    void repeatedIdempotencyKeyReturnsSamePayoutWithoutHoldingTwice() {
        UUID sellerId = giveSellerAvailableBalance(new BigDecimal("29.00"));
        UUID idempotencyKey = UUID.randomUUID();

        PayoutResponse first = payoutService.startPayout(sellerId, new BigDecimal("20.00"), idempotencyKey);
        PayoutResponse second = payoutService.startPayout(sellerId, new BigDecimal("20.00"), idempotencyKey);

        assertEquals(first.id(), second.id());
        assertEquals(first.providerPayoutId(), second.providerPayoutId());

        // 9.00 is still available, proving the 20.00 hold only happened once
        PayoutResponse remaining = payoutService.startPayout(sellerId, new BigDecimal("9.00"), UUID.randomUUID());
        assertEquals(PayoutStatus.IN_PROGRESS, remaining.status());
    }

    @Test
    void startPayoutAboveAvailableBalanceRollsBackPayoutRow() {
        UUID sellerId = giveSellerAvailableBalance(new BigDecimal("29.00"));
        UUID idempotencyKey = UUID.randomUUID();

        assertThrows(InsufficientBalanceException.class,
                () -> payoutService.startPayout(sellerId, new BigDecimal("50.00"), idempotencyKey));

        assertTrue(payoutRepository.findByIdempotencyKey(idempotencyKey).isEmpty());
    }

    private UUID giveSellerAvailableBalance(BigDecimal sellerNet) {
        UUID sellerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        BigDecimal commission = new BigDecimal("5.00");
        BigDecimal total = sellerNet.add(commission);

        events.publishEvent(new OrderPaidEvent(orderId, sellerId, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                total, sellerNet, commission, BigDecimal.ZERO));
        events.publishEvent(new OrderCompletedEvent(orderId, sellerId, Currency.DEFAULT,
                total, sellerNet, commission, BigDecimal.ZERO));
        return sellerId;
    }
}