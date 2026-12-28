package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.IdempotencyKeyException;
import com.wick66d.gamix_spring.exception.RefundNotAllowedException;
import com.wick66d.gamix_spring.exception.RefundNotFoundException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.RefundDecision;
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
public class RefundServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-23T09:00:00Z");
    private static final String PROVIDER_PAYMENT_ID = "mock-provider-1";

    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID BUYER_ID = UUID.randomUUID();
    private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();
    private static final Duration PAYMENT_TIMEOUT = Duration.ofMinutes(30);
    @Mock
    private RefundRepository refundRepository;

    @Mock
    private PaymentGateway paymentGateway;
    @Mock
    private OrderService orderService;
    private RefundService refundService;
    @Mock
    private PaymentRepository paymentRepository;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        refundService = new RefundService(refundRepository, fixedClock, paymentRepository,
                paymentGateway, orderService);
    }

    @Test
    void startRefundCreatesProviderSessionFromOrder() {
        UUID orderId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();
        UUID refundId = UUID.randomUUID();
        Payment payment = capturedPayment(orderId);

        when(paymentRepository.findByOrderIdAndStatus(orderId, PaymentStatus.CAPTURED)).thenReturn(Optional.of(payment));
        when(refundRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(refundRepository.saveAndFlush(any(Refund.class))).thenAnswer(invocation -> {
            Refund refund = invocation.getArgument(0);
            ReflectionTestUtils.setField(refund, "id", refundId);
            return refund;
        });
        when(paymentGateway.refund(any(PaymentGatewayRequest.class)))
                .thenReturn(new PaymentGatewaySession(PROVIDER_PAYMENT_ID,
                        "/refunds/mock/begin/" + PROVIDER_PAYMENT_ID));

        RefundDecision decision = RefundDecision.sellerDidNotStart();
        RefundResponse refundResponse = refundService.startRefund(orderId, idempotencyKey, decision);

        assertEquals(refundId, refundResponse.id());
        assertEquals(orderId, refundResponse.orderId());
        assertEquals(RefundStatus.IN_PROGRESS, refundResponse.refundStatus());
        assertEquals(PROVIDER_PAYMENT_ID, refundResponse.providerRefundId());
        assertEquals("MOCK", refundResponse.provider());

        verify(orderService).startRefundProcess(orderId, decision);
        verify(orderService, never()).markAsRefunded(any());   // the provider hasn't confirmed yet
        verify(paymentGateway).refund(any(PaymentGatewayRequest.class));
    }

    @Test
    void captureMockRefundMarksPaymentOrderRefundAsRefunded() {
        // Given: what do the collaborators answer?
        UUID orderId = UUID.randomUUID();
        Payment payment = capturedPayment(orderId);
        Refund refund = processingRefund(newRefund(orderId, UUID.randomUUID(), NOW), NOW);

        when(refundRepository.findByProviderRefundIdAndProvider("test-refund-id", "MOCK"))
                .thenReturn(Optional.of(refund));
        when(paymentRepository.existsByOrderIdAndBuyerId(orderId, BUYER_ID)).thenReturn(true);
        when(paymentRepository.findByOrderIdAndStatus(orderId, PaymentStatus.CAPTURED))
                .thenReturn(Optional.of(payment));

        // When: one call
        refundService.captureMockRefund("test-refund-id", BUYER_ID);

        // Then: what changed, and who was told?
        assertEquals(RefundStatus.COMPLETED, refund.getStatus());
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals(NOW, payment.getRefundedAt());
        verify(orderService).markAsRefunded(orderId);
    }

    @Test
    void failMockRefundMarksRefundAsFailed() {
        // Given: what do the collaborators answer?
        UUID orderId = UUID.randomUUID();
        Refund refund = processingRefund(newRefund(orderId, UUID.randomUUID(), NOW), NOW);

        when(refundRepository.findByProviderRefundIdAndProvider("test-refund-id", "MOCK"))
                .thenReturn(Optional.of(refund));
        when(paymentRepository.existsByOrderIdAndBuyerId(orderId, BUYER_ID)).thenReturn(true);

        // When: one call
        refundService.failMockRefund("test-refund-id", BUYER_ID, "test-reason");

        // Then: what changed, and who was told?
        assertEquals(RefundStatus.FAILED, refund.getStatus());
        assertEquals(NOW, refund.getFailedAt());
        assertEquals("test-reason", refund.getFailureReason());
        verifyNoInteractions(orderService);   // the order keeps waiting in REFUND_PENDING for a retry
    }

    //EDGE CASES
    @Test
    void startRefundOnCompletedIdempotencyKeyReturnsSameRefund() {
        // Given: what do the collaborators answer?
        UUID orderId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();

        Refund refund = completedRefund(processingRefund(newRefund(orderId, idempotencyKey, NOW), NOW), NOW);
        UUID refundId = UUID.randomUUID();
        ReflectionTestUtils.setField(refund, "id", refundId);

        when(refundRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(refund));

        // When: one call
        RefundResponse sameRefund = refundService.startRefund(orderId, idempotencyKey, RefundDecision.sellerDidNotStart());

        // Then: what changed, and who was told?
        verifyNoInteractions(orderService);
        verifyNoInteractions(paymentGateway);
        verify(refundRepository, never()).saveAndFlush(any());

        assertEquals(refundId, sameRefund.id());
        assertEquals(orderId, sameRefund.orderId());
        assertEquals(RefundStatus.COMPLETED, sameRefund.refundStatus());
        assertEquals("test-refund-id", sameRefund.providerRefundId());

    }

    @Test
    void startRefundRejectsKeyThatBelongsToAnotherOrder() {
        UUID idempotencyKey = UUID.randomUUID();
        Refund refundOfOrderA = newRefund(UUID.randomUUID(), idempotencyKey, NOW);
        UUID orderB = UUID.randomUUID();

        when(refundRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.of(refundOfOrderA));

        assertThrows(IdempotencyKeyException.class,
                () -> refundService.startRefund(orderB, idempotencyKey, RefundDecision.sellerDidNotStart()));

        verifyNoInteractions(orderService, paymentGateway);
        verify(refundRepository, never()).saveAndFlush(any());
    }

    @Test
    void balanceRefundIsFinishedAtOnceWithoutAProvider() {
        UUID orderId = UUID.randomUUID();
        Payment payment = new Payment(orderId, BUYER_ID, "BALANCE", new BigDecimal("22.00"), Currency.EUR, IDEMPOTENCY_KEY, NOW);
        payment.markCapturedImmediately("balance_1", NOW);
        when(refundRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(paymentRepository.findByOrderIdAndStatus(orderId, PaymentStatus.CAPTURED)).thenReturn(Optional.of(payment));

        RefundResponse response = refundService.startRefund(orderId, UUID.randomUUID(),
                RefundDecision.sellerAcceptedDispute(UUID.randomUUID()));

        assertEquals(RefundStatus.COMPLETED, response.refundStatus());
        assertEquals("BALANCE", response.provider());
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        verify(orderService).markAsRefunded(orderId);
        verifyNoInteractions(paymentGateway);
    }

    @Test
    void strangerCannotAnswerForTheProvider() {
        UUID orderId = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        Refund refund = processingRefund(newRefund(orderId, UUID.randomUUID(), NOW), NOW);
        when(refundRepository.findByProviderRefundIdAndProvider("test-refund-id", "MOCK")).thenReturn(Optional.of(refund));
        when(paymentRepository.existsByOrderIdAndBuyerId(orderId, stranger)).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> refundService.captureMockRefund("test-refund-id", stranger));
        assertThrows(UnauthorizedException.class, () -> refundService.failMockRefund("test-refund-id", stranger, "reason"));

        assertEquals(RefundStatus.IN_PROGRESS, refund.getStatus());
        verifyNoInteractions(orderService);
    }

    // Retry

    @Test
    void retrySendsTheMoneyAgainWithoutTouchingTheOrder() {
        UUID orderId = UUID.randomUUID();
        Refund failed = processingRefund(newRefund(orderId, UUID.randomUUID(), NOW), NOW);
        failed.markFailed("Card expired", NOW);
        when(refundRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(paymentRepository.findByOrderIdAndStatusForUpdate(orderId, PaymentStatus.CAPTURED))
                .thenReturn(Optional.of(capturedPayment(orderId)));
        when(refundRepository.findFirstByOrderIdOrderByCreatedAtDesc(orderId)).thenReturn(Optional.of(failed));
        when(paymentGateway.refund(any(PaymentGatewayRequest.class)))
                .thenReturn(new PaymentGatewaySession("second-attempt", "/refunds/mock/begin/second-attempt"));

        RefundResponse retry = refundService.retryRefund(orderId, UUID.randomUUID());

        assertEquals(RefundStatus.IN_PROGRESS, retry.refundStatus());
        assertEquals("second-attempt", retry.providerRefundId());
        assertEquals(RefundStatus.FAILED, failed.getStatus());   // the first attempt stays as a record
        verifyNoInteractions(orderService);
    }

    @Test
    void refundInProgressCannotBeRetried() {
        UUID orderId = UUID.randomUUID();
        when(refundRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(paymentRepository.findByOrderIdAndStatusForUpdate(orderId, PaymentStatus.CAPTURED))
                .thenReturn(Optional.of(capturedPayment(orderId)));
        when(refundRepository.findFirstByOrderIdOrderByCreatedAtDesc(orderId))
                .thenReturn(Optional.of(processingRefund(newRefund(orderId, UUID.randomUUID(), NOW), NOW)));

        assertThrows(RefundNotAllowedException.class, () -> refundService.retryRefund(orderId, UUID.randomUUID()));

        verify(refundRepository, never()).saveAndFlush(any());
        verifyNoInteractions(paymentGateway);
    }

    @Test
    void orderThatWasNeverRefundedHasNothingToRetry() {
        UUID orderId = UUID.randomUUID();
        when(refundRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(paymentRepository.findByOrderIdAndStatusForUpdate(orderId, PaymentStatus.CAPTURED))
                .thenReturn(Optional.of(capturedPayment(orderId)));
        when(refundRepository.findFirstByOrderIdOrderByCreatedAtDesc(orderId)).thenReturn(Optional.empty());

        assertThrows(RefundNotFoundException.class, () -> refundService.retryRefund(orderId, UUID.randomUUID()));

        verifyNoInteractions(paymentGateway);
    }

    // Helpers: build each state through real transitions, like OrderFixtures
    private Payment capturedPayment(UUID orderId) {
        Payment payment = newPayment(orderId);
        payment.startProcessing(PROVIDER_PAYMENT_ID, "/payments/mock/checkout/" + PROVIDER_PAYMENT_ID, NOW.plus(PAYMENT_TIMEOUT));
        payment.markCaptured(NOW);
        return payment;
    }

    private Payment newPayment(UUID orderId) {
        return new Payment(orderId, BUYER_ID, "MOCK",
                new BigDecimal("22.00"), Currency.EUR, IDEMPOTENCY_KEY,
                Instant.parse("2026-08-05T09:00:00Z"));
    }

    private Refund completedRefund(Refund refund, Instant now) {
        refund.markCompleted(now);
        return refund;
    }

    private Refund processingRefund(Refund refund, Instant now) {
        refund.startProcessing("test-refund-id", now);
        return refund;
    }

    private Refund newRefund(UUID orderId, UUID idempotencyKey, Instant now) {
        return new Refund(new BigDecimal("22.00"), Currency.DEFAULT, "MOCK", orderId, idempotencyKey, now);
    }

}
