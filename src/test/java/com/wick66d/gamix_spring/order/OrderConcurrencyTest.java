package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.InsufficientBalanceException;
import com.wick66d.gamix_spring.exception.InvalidOrderTransitionException;
import com.wick66d.gamix_spring.ledger.*;
import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.support.MutableClock;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
class OrderConcurrencyTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private static final Instant NOW = Instant.parse("2026-09-30T08:40:00Z");

    @Autowired
    private ApplicationEventPublisher events;
    @Autowired
    private LedgerAccountRepository accountRepository;
    @Autowired
    private LedgerTransferRepository transferRepository;
    @Autowired
    private LedgerPostingRepository ledgerPostingRepository;
    @Autowired
    private MutableClock testClock;
    @Autowired
    private SellerBalances sellerBalances;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OrderService orderService;

    @TestConfiguration(proxyBeanMethods = false)
    static class TestClockConfiguration {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW, ZoneOffset.UTC);
        }
    }

    @RepeatedTest(10)
    void autoCompleteAndOpenDisputeWorks() throws Exception {
        Order savedOrder = orderRepository.saveAndFlush(OrderFixtures.manualDeliveredOrder(UUID.randomUUID()));
        events.publishEvent(new OrderPaidEvent(
                savedOrder.getId(),
                savedOrder.getOrderItem().getSellerId(),
                savedOrder.getPaymentMethod(),
                savedOrder.getCurrency(),
                savedOrder.getTotalAmount(),
                savedOrder.getSellerNet(),
                savedOrder.getCommission(),
                savedOrder.getBuyerFee()
        ));
        testClock.setInstant(savedOrder.getAutoCompleteAt().plusSeconds(1));

        int threads = 2;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            // Thread 1: autocompletes order
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                try {
                    orderService.autoComplete(savedOrder.getId());
                } catch (OptimisticLockingFailureException | InvalidOrderTransitionException ignored) {
                }
                return null;
            }));

            // Thread 2: tries to open dispute for the same order
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                try {
                    orderService.startDispute(savedOrder.getId(), OrderFixtures.BUYER_ID);
                } catch (OptimisticLockingFailureException | InvalidOrderTransitionException ignored) {
                }
                return null;
            }));

            ready.await();
            go.countDown();
            for (Future<?> f : futures) {
                f.get(10, TimeUnit.SECONDS);
            }
        }

        Order finalOrder = orderRepository.findById(savedOrder.getId()).orElseThrow();
        assertTrue(finalOrder.getOrderStatus() == OrderStatus.COMPLETED
                || finalOrder.getOrderStatus() == OrderStatus.DISPUTED);

        if (finalOrder.getOrderStatus() == OrderStatus.COMPLETED) {
            assertTrue(ledgerPostingRepository.existsByTypeAndReferenceId(PostingType.ORDER_COMPLETED, savedOrder.getId()));
            assertNull(finalOrder.getDisputedAt());
        } else {
            assertFalse(ledgerPostingRepository.existsByTypeAndReferenceId(PostingType.ORDER_COMPLETED, savedOrder.getId()));
            assertNull(finalOrder.getCompletedAt());
        }
    }

    @RepeatedTest(20)
    void postRefundClawbackAgainstStartPayout() throws Exception {
        UUID sellerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(orderId, sellerId, PaymentMethod.EXTERNAL, Currency.EUR,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("5.00"), new BigDecimal("5.00")));
        events.publishEvent(new OrderCompletedEvent(orderId, sellerId, Currency.EUR,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("5.00"), new BigDecimal("5.00")));

        int threads = 2;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger rejected = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            // Thread 1: tries to payout €90
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                try {
                    sellerBalances.hold(UUID.randomUUID(), new BigDecimal("90.00"), sellerId, Currency.DEFAULT);
                } catch (InsufficientBalanceException e) {
                    rejected.incrementAndGet();
                }
                return null;
            }));

            // Thread 2: post-completion refund clawback of €90
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                events.publishEvent(new OrderRefundedEvent(orderId, UUID.randomUUID(), sellerId, PaymentMethod.EXTERNAL, true,
                        Currency.DEFAULT, new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("5.00"), new BigDecimal("5.00")));
                return null;
            }));

            ready.await();
            go.countDown();
            for (Future<?> f : futures) {
                f.get(10, TimeUnit.SECONDS);
            }
        }

        BigDecimal available = balance(LedgerType.SELLER_AVAILABLE, sellerId);
        BigDecimal payoutPending = balance(LedgerType.SELLER_PAYOUT_PENDING, sellerId);

        assertEquals(0, BigDecimal.ZERO.compareTo(available.add(payoutPending)));

        if (rejected.get() == 1) {
            assertEquals(0, BigDecimal.ZERO.compareTo(available));
            assertEquals(0, BigDecimal.ZERO.compareTo(payoutPending));
        } else {
            assertEquals(0, new BigDecimal("-90.00").compareTo(available));
            assertEquals(0, new BigDecimal("90.00").compareTo(payoutPending));
        }
    }

    private BigDecimal balance(LedgerType type, UUID sellerId) {
        LedgerAccount account = accountRepository.findByTypeAndOwnerIdAndCurrency(type, sellerId, Currency.EUR)
                .orElse(null);
        if (account == null) {
            return BigDecimal.ZERO;
        }
        return transferRepository.balanceOf(account);
    }
}