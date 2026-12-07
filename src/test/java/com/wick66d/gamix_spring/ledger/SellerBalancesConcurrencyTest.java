package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.exception.InsufficientBalanceException;
import com.wick66d.gamix_spring.order.OrderCompletedEvent;
import com.wick66d.gamix_spring.order.OrderPaidEvent;
import com.wick66d.gamix_spring.shared.Currency;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
class SellerBalancesConcurrencyTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private SellerBalances sellerBalances;
    @Autowired
    private ApplicationEventPublisher events;
    @Autowired
    private LedgerAccountRepository accountRepository;
    @Autowired
    private LedgerTransferRepository transferRepository;

    private final UUID sellerId = UUID.randomUUID();

    @BeforeEach
    void giveSellerMoney() {
        UUID orderId = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(orderId, sellerId, Currency.EUR,
                new BigDecimal("49.00"), new BigDecimal("29.00"), new BigDecimal("20.00"), new BigDecimal("0.00")));
        events.publishEvent(new OrderCompletedEvent(orderId, sellerId, Currency.EUR,
                new BigDecimal("49.00"), new BigDecimal("29.00"), new BigDecimal("20.00"), new BigDecimal("0.00")));
    }

    @RepeatedTest(20)
    void onlyTwoHoldWinsWhenTenRaceForTheSameBalance() throws Exception {
        int threads = 10;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown(); // "I'm at the line"
                    go.await(); // wait for the shot
                    try {
                        sellerBalances.hold(UUID.randomUUID(), new BigDecimal("10.00"), sellerId, Currency.DEFAULT);
                        accepted.incrementAndGet();
                    } catch (InsufficientBalanceException e) {
                        rejected.incrementAndGet(); //not enough money
                    }
                    return null; // makes this a Callable, so await() may throw
                }));
            }

            ready.await(); //all 10 are parked
            go.countDown(); //release them together
            for (Future<?> f : futures) {
                f.get(10, TimeUnit.SECONDS);           // any OTHER exception (or a hang) fails the test here
            }
        }
        assertEquals(2, accepted.get());
        assertEquals(8, rejected.get());
        assertEquals(0, new BigDecimal("9.00").compareTo(balance(LedgerType.SELLER_AVAILABLE)));
        assertEquals(0, new BigDecimal("20.00").compareTo(balance(LedgerType.SELLER_PAYOUT_PENDING)));
    }

    private BigDecimal balance(LedgerType type) {
        LedgerAccount account = accountRepository.findByTypeAndOwnerIdAndCurrency(type, sellerId, Currency.EUR)
                .orElseThrow();
        return transferRepository.balanceOf(account);
    }
}
