package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.RefundNotAllowedException;
import com.wick66d.gamix_spring.shared.Currency;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
class RefundConcurrencyTest {
    private static final Instant YESTERDAY = Instant.parse("2026-12-25T10:00:00Z");
    private static final BigDecimal AMOUNT = new BigDecimal("22.00");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private RefundService refundService;
    @Autowired
    private RefundRepository refundRepository;
    @Autowired
    private PaymentRepository paymentRepository;

    @RepeatedTest(10)
    void twoAdminsRetryingAtOnceSendTheMoneyOnce() throws Exception {
        UUID orderId = orderWithAFailedRefund();
        int threads = 2;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger rejected = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("admin", null, "ROLE_ADMIN"));
                    ready.countDown();
                    go.await();
                    try {
                        refundService.retryRefund(orderId, UUID.randomUUID());
                    } catch (RefundNotAllowedException expected) {
                        rejected.incrementAndGet();
                    }
                    return null;
                }));
            }

            ready.await();
            go.countDown();
            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        }

        assertEquals(1, rejected.get());
        List<RefundStatus> statuses = refundRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(Refund::getStatus).toList();
        assertEquals(List.of(RefundStatus.IN_PROGRESS, RefundStatus.FAILED), statuses);
    }

    @Test
    void databaseRejectsASecondLiveRefundEvenWithoutTheCheck() {
        UUID orderId = orderWithAFailedRefund();
        refundRepository.saveAndFlush(new Refund(AMOUNT, Currency.EUR, "MOCK", orderId, UUID.randomUUID(), Instant.now()));

        assertThrows(DataIntegrityViolationException.class, () -> refundRepository.saveAndFlush(
                new Refund(AMOUNT, Currency.EUR, "MOCK", orderId, UUID.randomUUID(), Instant.now())));
    }

    private UUID orderWithAFailedRefund() {
        UUID orderId = UUID.randomUUID();
        Payment payment = new Payment(orderId, UUID.randomUUID(), "MOCK", AMOUNT, Currency.EUR, UUID.randomUUID(), YESTERDAY);
        payment.startProcessing("mock_" + orderId, "/checkout", YESTERDAY.plusSeconds(60));
        payment.markCaptured(YESTERDAY);
        paymentRepository.saveAndFlush(payment);

        Refund refund = new Refund(AMOUNT, Currency.EUR, "MOCK", orderId, UUID.randomUUID(), YESTERDAY);
        refund.startProcessing("mockRefund_" + orderId, YESTERDAY);
        refund.markFailed("Card expired", YESTERDAY);
        refundRepository.saveAndFlush(refund);
        return orderId;
    }
}
