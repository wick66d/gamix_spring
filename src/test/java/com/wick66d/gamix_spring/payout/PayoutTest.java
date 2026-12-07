package com.wick66d.gamix_spring.payout;

import com.wick66d.gamix_spring.exception.InvalidPayoutTransitionException;
import com.wick66d.gamix_spring.exception.PayoutNotAllowedException;
import com.wick66d.gamix_spring.shared.Currency;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class PayoutTest {

    @Test
    void newPayoutDefaultsStatusAndCurrency() {
        Instant now = Instant.now();

        Payout payout = newPayout(now);

        assertEquals(PayoutStatus.REQUESTED, payout.getStatus());
        assertEquals(Currency.EUR, payout.getCurrency());
        assertEquals(now, payout.getCreatedAt());
    }

    @Test
    void newPayoutDiffCurrencyThrows() {
        assertThrows(PayoutNotAllowedException.class, this::newPayoutUSDCurrency);
    }

    @Test
    void newPayoutCanStartProcessing() {
        Instant now = Instant.now();

        Payout payout = newPayout(now);
        payout.startProcessing("MOCKID", now);

        assertEquals(PayoutStatus.IN_PROGRESS, payout.getStatus());
        assertEquals(now, payout.getStartedProcessingAt());
    }

    @Test
    void newPayoutCantFail() {
        Instant now = Instant.now();

        Payout payout = newPayout(now);

        assertEquals(PayoutStatus.REQUESTED, payout.getStatus());
        assertEquals(now, payout.getCreatedAt());

        Instant failedAt = Instant.now().plusSeconds(10L);

        assertThrows(InvalidPayoutTransitionException.class, () -> payout.markFailed("mock failure", failedAt));
    }

    @Test
    void newPayoutCantComplete() {
        Instant now = Instant.now();

        Payout payout = newPayout(now);

        assertEquals(PayoutStatus.REQUESTED, payout.getStatus());
        assertEquals(now, payout.getCreatedAt());

        Instant completedAt = Instant.now().plusSeconds(10L);

        assertThrows(InvalidPayoutTransitionException.class, () -> payout.markCompleted(completedAt));
    }

    @Test
    void startProcessingCanComplete() {
        Instant now = Instant.now();

        Payout payout = newPayout(now);
        payout.startProcessing("MOCKID", now);

        assertEquals(PayoutStatus.IN_PROGRESS, payout.getStatus());
        assertEquals(now, payout.getStartedProcessingAt());

        Instant completedAt = now.plusSeconds(10L);
        payout.markCompleted(completedAt);

        assertEquals(PayoutStatus.COMPLETED, payout.getStatus());
        assertEquals(completedAt, payout.getCompletedAt());
    }

    @Test
    void startProcessingCanFail() {
        Instant now = Instant.now();

        Payout payout = newPayout(now);
        payout.startProcessing("MOCKID", now);

        assertEquals(PayoutStatus.IN_PROGRESS, payout.getStatus());
        assertEquals(now, payout.getStartedProcessingAt());

        Instant failedAt = now.plusSeconds(10L);
        payout.markFailed("communication abrupted", failedAt);

        assertEquals("communication abrupted", payout.getFailureReason());
        assertEquals(PayoutStatus.FAILED, payout.getStatus());
        assertEquals(failedAt, payout.getFailedAt());
    }


    private void newPayoutUSDCurrency() {
        new Payout(BigDecimal.valueOf(6.00), UUID.randomUUID(), Currency.USD, "MockProvider", UUID.randomUUID(), Instant.now());
    }

    private Payout newPayout(Instant now) {
        return new Payout(BigDecimal.valueOf(6.00), UUID.randomUUID(), Currency.EUR, "MockProvider", UUID.randomUUID(), now);
    }
}
