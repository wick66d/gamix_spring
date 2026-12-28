package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.InvalidRefundTransitionException;
import com.wick66d.gamix_spring.exception.RefundNotAllowedException;
import com.wick66d.gamix_spring.shared.Currency;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class RefundTest {
    private static final BigDecimal AMOUNT = new BigDecimal("19.99");
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();
    public static final Instant NOW = Instant.parse("2026-12-23T21:41:00Z");

    // Constructed refund
    @Test
    void newRefundStartsAsRequested() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        assertEquals(RefundStatus.REQUESTED, refund.getStatus());

        assertEquals(ORDER_ID, refund.getOrderId());
        assertEquals(IDEMPOTENCY_KEY, refund.getIdempotencyKey());
        assertEquals(AMOUNT, refund.getAmount());
        assertEquals(Currency.DEFAULT, refund.getCurrency());
        assertEquals(NOW, refund.getCreatedAt());
    }

    @Test
    void newRefundZeroAmountThrows() {
        assertThrows(RefundNotAllowedException.class, () -> newRefund(new BigDecimal("0.00"), Currency.DEFAULT));
    }

    @Test
    void newRefundNegativeAmountThrows() {
        assertThrows(RefundNotAllowedException.class, () -> newRefund(new BigDecimal("-2.00"), Currency.DEFAULT));
    }

    @Test
    void newRefundNotEURThrows() {
        assertThrows(RefundNotAllowedException.class, () -> newRefund(new BigDecimal("10.00"), Currency.USD));
    }

    //STARTPROCESSING
    @Test
    void processingRefundProcessesAsRequested() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        refund.startProcessing("test-provider-id", NOW);

        assertEquals("test-provider-id", refund.getProviderRefundId());
        assertEquals(RefundStatus.IN_PROGRESS, refund.getStatus());
        assertEquals(NOW, refund.getStartedProcessingAt());
    }

    @Test
    void processingRefundNotRequestedStatusThrows() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        refund.startProcessing("test-provider-id", NOW);
        refund.markCompleted(NOW);

        assertThrows(InvalidRefundTransitionException.class, () -> refund.startProcessing("TEST-PROVIDER-ID", NOW));
    }


    //COMPLETING REFUND
    @Test
    void completingRefundCompletesAsRequested() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        refund.startProcessing("test-provider-id", NOW);
        refund.markCompleted(NOW);

        assertEquals(RefundStatus.COMPLETED, refund.getStatus());
        assertEquals(NOW, refund.getCompletedAt());
    }

    @Test
    void doubleCompletingRefundReturns() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        refund.startProcessing("test-provider-id", NOW);
        refund.markCompleted(NOW);

        assertEquals(RefundStatus.COMPLETED, refund.getStatus());
        assertEquals(NOW, refund.getCompletedAt());

        refund.markCompleted(NOW.plusSeconds(25L));
        assertEquals(RefundStatus.COMPLETED, refund.getStatus());
        assertEquals(NOW, refund.getCompletedAt()); //still previous completed state
    }

    @Test
    void completingRefundNotProcessingStatusThrows() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        assertThrows(InvalidRefundTransitionException.class, () -> refund.markCompleted(NOW));
    }

    //MARKCOMPLETEDIMMEDIATELY
    @Test
    void markCompletedImmediatelyRefundCompletesAsRequested() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        refund.markCompletedImmediately("test-provider-refund", NOW);

        assertEquals("test-provider-refund", refund.getProviderRefundId());
        assertEquals(RefundStatus.COMPLETED, refund.getStatus());
        assertEquals(NOW, refund.getCompletedAt());
    }

    @Test
    void markCompletedImmediatelyRefundNotRequestedStatusThrows() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);
        refund.startProcessing("test-provider-id", NOW);
        assertThrows(InvalidRefundTransitionException.class, () -> refund.markCompletedImmediately("test-provider-refund", NOW));

    }

    //MARKFAILED
    @Test
    void failingRefundFailsAsRequested() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        refund.startProcessing("test-provider-id", NOW);
        refund.markFailed("no evidence", NOW);

        assertEquals(RefundStatus.FAILED, refund.getStatus());
        assertEquals("no evidence", refund.getFailureReason());
        assertEquals(NOW, refund.getFailedAt());
    }

    @Test
    void doubleFailingRefundReturns() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        refund.startProcessing("test-provider-id", NOW);
        refund.markFailed("no evidence", NOW);

        assertEquals(RefundStatus.FAILED, refund.getStatus());
        assertEquals("no evidence", refund.getFailureReason());
        assertEquals(NOW, refund.getFailedAt());

        refund.markFailed("no-evidence-2", NOW.plusSeconds(25L));
        assertEquals(RefundStatus.FAILED, refund.getStatus());
        assertEquals("no evidence", refund.getFailureReason()); //still previous completed state
        assertEquals(NOW, refund.getFailedAt()); //still previous completed state
    }

    @Test
    void cancellingRefundNotProcessingStatusThrows() {
        Refund refund = newRefund(AMOUNT, Currency.DEFAULT);

        assertThrows(InvalidRefundTransitionException.class, () -> refund.markFailed("no evidence", NOW));
    }


    private Refund newRefund(BigDecimal amount, Currency currency) {
        return new Refund(amount, currency, "test-provider", ORDER_ID, IDEMPOTENCY_KEY, NOW);
    }
}
