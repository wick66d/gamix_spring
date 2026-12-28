package com.wick66d.gamix_spring.payout;

import com.wick66d.gamix_spring.exception.IdempotencyKeyException;
import com.wick66d.gamix_spring.exception.InvalidPayoutTransitionException;
import com.wick66d.gamix_spring.exception.PayoutNotAllowedException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.ledger.SellerBalances;
import com.wick66d.gamix_spring.seller.SellerEligibility;
import com.wick66d.gamix_spring.shared.Currency;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PayoutServiceTest {
    private static final UUID PAYOUT_ID = UUID.randomUUID();
    private static final UUID SELLER_ID = UUID.randomUUID();
    private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();
    private static final String PROVIDER_PAYOUT_ID = "mock-provider-1";
    private static final String FAILURE_REASON = "Bank rejected transfer";
    private static final BigDecimal AMOUNT = new BigDecimal("29.00");
    private static final Duration PAYOUT_TIMEOUT = Duration.ofMinutes(30);
    private static final Instant NOW = Instant.parse("2026-12-06T09:00:00Z");

    @Mock
    private PayoutRepository payoutRepository;

    @Mock
    private SellerBalances sellerBalances;

    @Mock
    private PayoutGateway payoutGateway;

    @Mock
    private SellerEligibility sellerEligibility;

    private PayoutService payoutService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        payoutService = new PayoutService(payoutRepository, sellerBalances, payoutGateway, fixedClock, PAYOUT_TIMEOUT, sellerEligibility);
    }

    // Start payout

    @Test
    void startPayoutHoldsBalanceAndCreatesProviderSession() {
        UUID idempotencyKey = UUID.randomUUID();
        UUID payoutId = UUID.randomUUID();

        when(payoutRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(payoutGateway.providerName()).thenReturn("MOCK");
        when(payoutRepository.saveAndFlush(any(Payout.class))).thenAnswer(invocation -> {
            Payout payout = invocation.getArgument(0);
            ReflectionTestUtils.setField(payout, "id", payoutId);
            return payout;
        });
        when(payoutGateway.createSession(any(PayoutGatewayRequest.class)))
                .thenReturn(new PayoutGatewaySession(PROVIDER_PAYOUT_ID));

        PayoutResponse payoutResponse = payoutService.startPayout(SELLER_ID, AMOUNT, idempotencyKey);

        assertEquals(payoutId, payoutResponse.id());
        assertEquals(PayoutStatus.IN_PROGRESS, payoutResponse.status());
        assertEquals(PROVIDER_PAYOUT_ID, payoutResponse.providerPayoutId());

        verify(sellerBalances).hold(payoutId, AMOUNT, SELLER_ID, Currency.DEFAULT);
        verify(payoutGateway).createSession(any(PayoutGatewayRequest.class));
    }

    @Test
    void repeatedIdempotencyKeyReturnsExistingPayout() {
        Payout payout = processingPayout();
        when(payoutRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.of(payout));

        PayoutResponse response = payoutService.startPayout(SELLER_ID, AMOUNT, IDEMPOTENCY_KEY);

        assertEquals(PayoutStatus.IN_PROGRESS, response.status());
        verifyNoInteractions(sellerBalances, payoutGateway);
    }

    @Test
    void startPayoutBelowMinimumIsRejected() {
        when(payoutRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());

        assertThrows(PayoutNotAllowedException.class,
                () -> payoutService.startPayout(SELLER_ID, new BigDecimal("4.99"), IDEMPOTENCY_KEY));

        verify(payoutRepository, never()).saveAndFlush(any());
        verifyNoInteractions(sellerBalances, payoutGateway);
    }

    @Test
    void repeatedIdempotencyKeyWithDifferentAmountIsRejected() {
        Payout payout = processingPayout();
        when(payoutRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.of(payout));

        assertThrows(IdempotencyKeyException.class,
                () -> payoutService.startPayout(SELLER_ID, new BigDecimal("99.00"), IDEMPOTENCY_KEY));

        verifyNoInteractions(sellerBalances, payoutGateway);
    }

    @Test
    void repeatedIdempotencyKeyWithDifferentSellerIsRejected() {
        Payout payout = processingPayout();
        when(payoutRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.of(payout));

        assertThrows(IdempotencyKeyException.class,
                () -> payoutService.startPayout(UUID.randomUUID(), AMOUNT, IDEMPOTENCY_KEY));

        verifyNoInteractions(sellerBalances, payoutGateway);
    }

    @Test
    void duplicateFailureDoesNotTouchSellerBalances() {
        Payout payout = processingPayout();
        payout.markFailed(FAILURE_REASON, NOW);
        when(payoutRepository.findByProviderPayoutIdAndProvider(PROVIDER_PAYOUT_ID, "MOCK"))
                .thenReturn(Optional.of(payout));

        PayoutResponse result = payoutService.failMockPayout(PROVIDER_PAYOUT_ID, SELLER_ID, FAILURE_REASON);

        assertEquals(PayoutStatus.FAILED, result.status());
        verifyNoInteractions(sellerBalances);
    }

    @Test
    void failAfterPayoutCompletedIsRejectedAndSellerBalancesUntouched() {
        Payout payout = processingPayout();
        payout.markCompleted(NOW);
        when(payoutRepository.findByProviderPayoutIdAndProvider(PROVIDER_PAYOUT_ID, "MOCK"))
                .thenReturn(Optional.of(payout));

        assertThrows(InvalidPayoutTransitionException.class,
                () -> payoutService.failMockPayout(PROVIDER_PAYOUT_ID, SELLER_ID, FAILURE_REASON));

        verifyNoInteractions(sellerBalances);
    }

    @Test
    void captureByAnotherSellerIsRejected() {
        Payout payout = processingPayout();
        when(payoutRepository.findByProviderPayoutIdAndProvider(PROVIDER_PAYOUT_ID, "MOCK"))
                .thenReturn(Optional.of(payout));

        assertThrows(UnauthorizedException.class,
                () -> payoutService.captureMockPayout(PROVIDER_PAYOUT_ID, UUID.randomUUID()));

        verifyNoInteractions(sellerBalances);
    }

    @Test
    void failByAnotherSellerIsRejected() {
        Payout payout = processingPayout();
        when(payoutRepository.findByProviderPayoutIdAndProvider(PROVIDER_PAYOUT_ID, "MOCK"))
                .thenReturn(Optional.of(payout));

        assertThrows(UnauthorizedException.class,
                () -> payoutService.failMockPayout(PROVIDER_PAYOUT_ID, UUID.randomUUID(), FAILURE_REASON));

        verifyNoInteractions(sellerBalances);
    }

    // Capture

    @Test
    void capturingPayoutSettlesSellerBalance() {
        Payout payout = processingPayout();
        when(payoutRepository.findByProviderPayoutIdAndProvider(PROVIDER_PAYOUT_ID, "MOCK"))
                .thenReturn(Optional.of(payout));

        PayoutResponse result = payoutService.captureMockPayout(PROVIDER_PAYOUT_ID, SELLER_ID);

        assertEquals(PayoutStatus.COMPLETED, result.status());
        verify(sellerBalances).settle(PAYOUT_ID, AMOUNT, SELLER_ID, Currency.DEFAULT);
        verify(sellerBalances, never()).release(any(), any(), any(), any());
    }

    @Test
    void duplicateCaptureDoesNotTouchSellerBalances() {
        Payout payout = processingPayout();
        payout.markCompleted(NOW);
        when(payoutRepository.findByProviderPayoutIdAndProvider(PROVIDER_PAYOUT_ID, "MOCK"))
                .thenReturn(Optional.of(payout));

        PayoutResponse result = payoutService.captureMockPayout(PROVIDER_PAYOUT_ID, SELLER_ID);

        assertEquals(PayoutStatus.COMPLETED, result.status());
        verifyNoInteractions(sellerBalances);
    }

    @Test
    void captureAfterPayoutFailedIsRejectedAndSellerBalancesUntouched() {
        Payout payout = processingPayout();
        payout.markFailed(FAILURE_REASON, NOW);
        when(payoutRepository.findByProviderPayoutIdAndProvider(PROVIDER_PAYOUT_ID, "MOCK"))
                .thenReturn(Optional.of(payout));

        assertThrows(InvalidPayoutTransitionException.class,
                () -> payoutService.captureMockPayout(PROVIDER_PAYOUT_ID, SELLER_ID));

        verifyNoInteractions(sellerBalances);
    }

    // Failure

    @Test
    void failingPayoutReleasesSellerBalance() {
        Payout payout = processingPayout();
        when(payoutRepository.findByProviderPayoutIdAndProvider(PROVIDER_PAYOUT_ID, "MOCK"))
                .thenReturn(Optional.of(payout));

        PayoutResponse result = payoutService.failMockPayout(PROVIDER_PAYOUT_ID, SELLER_ID, FAILURE_REASON);

        assertEquals(PayoutStatus.FAILED, result.status());
        verify(sellerBalances).release(PAYOUT_ID, AMOUNT, SELLER_ID, Currency.DEFAULT);
        verify(sellerBalances, never()).settle(any(), any(), any(), any());
    }

    // Helpers

    private Payout newPayout() {
        Payout payout = new Payout(AMOUNT, SELLER_ID, Currency.DEFAULT, "MOCK",
                IDEMPOTENCY_KEY, Instant.parse("2026-08-05T09:00:00Z"));
        ReflectionTestUtils.setField(payout, "id", PAYOUT_ID);
        return payout;
    }

    private Payout processingPayout() {
        Payout payout = newPayout();
        payout.startProcessing(PROVIDER_PAYOUT_ID, NOW);
        return payout;
    }
}