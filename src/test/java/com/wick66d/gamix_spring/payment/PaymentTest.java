package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.InvalidPaymentTransitionException;
import com.wick66d.gamix_spring.global_enums.Currency;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;


public class PaymentTest {
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID BUYER_ID = UUID.randomUUID();
    private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();
    public static final Instant NOW = Instant.parse("2026-07-17T21:41:00Z");


    @Test
    void newPaymentStartsAsNotStarted() {
        Payment payment = newPayment();

        assertEquals(PaymentStatus.NOT_STARTED, payment.getStatus());

        assertEquals(ORDER_ID, payment.getOrderId());
        assertEquals(BUYER_ID, payment.getBuyerId());
        assertEquals(new BigDecimal("22.00"), payment.getAmount());
    }

    @Test
    void startingPaymentStoresProviderSession() {
        Payment payment = newPayment();

        payment.startProcessing("mock-payment-1",
                "/payments/mock/checkout/mock-payment-1", NOW);

        assertEquals(PaymentStatus.PROCESSING, payment.getStatus());

        assertEquals("mock-payment-1", payment.getProviderPaymentId());
    }

    @Test
    void processingPaymentCanBeCaptured() {
        Payment payment = processingPayment();

        Instant capturedAt = Instant.parse("2026-08-05T10:00:00Z");

        payment.markCaptured(capturedAt);

        assertEquals(PaymentStatus.CAPTURED, payment.getStatus());

        assertEquals(capturedAt, payment.getCompletedAt());
    }

    @Test
    void paymentCannotBeCapturedBeforeProcessing() {
        Payment payment = newPayment();

        assertThrows(InvalidPaymentTransitionException.class, () -> payment.markCaptured(Instant.now()));
    }

    @Test
    void processingPaymentCanFail() {
        Payment payment = processingPayment();

        Instant failedAt = Instant.parse("2026-08-05T10:00:00Z");

        payment.markFailed(failedAt);

        assertEquals(PaymentStatus.FAILED, payment.getStatus());

        assertEquals(failedAt, payment.getCompletedAt());
    }

    private Payment newPayment() {
        return new Payment(ORDER_ID, BUYER_ID, "MOCK",
                new BigDecimal("22.00"), Currency.EUR, IDEMPOTENCY_KEY,
                Instant.parse("2026-08-05T09:00:00Z"));
    }

    private Payment processingPayment() {
        Payment payment = newPayment();
        payment.startProcessing("mock-payment-1",
                "/payments/mock/checkout/mock-payment-1", NOW);
        return payment;
    }
}
