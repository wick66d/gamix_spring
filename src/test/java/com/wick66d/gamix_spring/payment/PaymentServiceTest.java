package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.IdempotencyKeyException;
import com.wick66d.gamix_spring.exception.InsufficientBalanceException;
import com.wick66d.gamix_spring.exception.InvalidPaymentTransitionException;
import com.wick66d.gamix_spring.ledger.SellerBalances;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.PayableOrder;
import com.wick66d.gamix_spring.order.PaymentMethod;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID BUYER_ID = UUID.randomUUID();
    private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();
    private static final String PROVIDER_PAYMENT_ID = "mock-provider-1";
    private static final Duration PAYMENT_TIMEOUT = Duration.ofMinutes(30);

    private static final Instant NOW = Instant.parse("2026-08-29T09:00:00Z");

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentGateway paymentGateway;

    @Mock
    private OrderService orderService;

    @Mock
    private SellerBalances sellerBalances;

    @Mock
    private SellerEligibility sellerEligibility;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        paymentService = new PaymentService(paymentRepository, paymentGateway, orderService, fixedClock,
                PAYMENT_TIMEOUT, sellerBalances, sellerEligibility);
    }

    // Start payment

    @Test
    void startPaymentCreatesProviderSessionFromOrder() {
        UUID orderId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        PayableOrder payableOrder = new PayableOrder(orderId, buyerId, new BigDecimal("22.00"), Currency.EUR);

        when(paymentRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(orderService.beginPayment(eq(orderId), eq(buyerId), eq(PaymentMethod.EXTERNAL))).thenReturn(payableOrder);
        when(paymentGateway.providerName()).thenReturn("MOCK");
        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            ReflectionTestUtils.setField(payment, "id", paymentId);
            return payment;
        });
        when(paymentGateway.createSession(any(PaymentGatewayRequest.class)))
                .thenReturn(new PaymentGatewaySession(PROVIDER_PAYMENT_ID,
                        "/payments/mock/checkout/" + PROVIDER_PAYMENT_ID));

        PaymentResponse paymentResponse = paymentService.startPayment(orderId, buyerId, idempotencyKey);

        assertEquals(paymentId, paymentResponse.paymentId());
        assertEquals(orderId, paymentResponse.orderId());
        assertEquals(PaymentStatus.PROCESSING, paymentResponse.status());
        assertEquals(PROVIDER_PAYMENT_ID, paymentResponse.providerPaymentId());

        verify(orderService).beginPayment(eq(orderId), eq(buyerId), eq(PaymentMethod.EXTERNAL));
        verify(paymentGateway).createSession(any(PaymentGatewayRequest.class));
    }

    @Test
    void repeatedIdempotencyKeyReturnsExistingPayment() {
        Payment existing = processingPayment();
        when(paymentRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.of(existing));
        when(paymentGateway.providerName()).thenReturn("MOCK");

        PaymentResponse response = paymentService.startPayment(ORDER_ID, BUYER_ID, IDEMPOTENCY_KEY);

        assertEquals(PaymentStatus.PROCESSING, response.status());
        verifyNoInteractions(orderService);
        verify(paymentGateway, never()).createSession(any());
    }

    // Pay with balance

    @Test
    void startPaymentWithBalanceDebitsLedgerCapturesImmediatelyAndConfirmsOrder() {
        UUID orderId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        BigDecimal total = new BigDecimal("20.00");

        PayableOrder payableOrder = new PayableOrder(orderId, buyerId, total, Currency.EUR);

        when(paymentRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(orderService.beginPayment(orderId, buyerId, PaymentMethod.BALANCE)).thenReturn(payableOrder);
        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            ReflectionTestUtils.setField(payment, "id", paymentId);
            return payment;
        });

        PaymentResponse response = paymentService.startPaymentWithBalance(orderId, buyerId, idempotencyKey);

        assertEquals(paymentId, response.paymentId());
        assertEquals(orderId, response.orderId());
        assertEquals(PaymentStatus.CAPTURED, response.status());
        assertEquals("balance_" + paymentId, response.providerPaymentId());

        verify(sellerEligibility).requireVerifiedSeller(buyerId);
        verify(orderService).beginPayment(orderId, buyerId, PaymentMethod.BALANCE);
        verify(sellerBalances).debitForOrder(orderId, buyerId, total, Currency.EUR);
        verify(orderService).markPaymentCaptured(orderId);
        verifyNoInteractions(paymentGateway);
    }

    @Test
    void startPaymentWithBalanceRepeatedIdempotencyKeyReturnsExistingPayment() {
        Payment existing = new Payment(ORDER_ID, BUYER_ID, "BALANCE",
                new BigDecimal("20.00"), Currency.EUR, IDEMPOTENCY_KEY, NOW);
        existing.markCapturedImmediately("balance_" + UUID.randomUUID(), NOW);
        when(paymentRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.of(existing));

        PaymentResponse response = paymentService.startPaymentWithBalance(ORDER_ID, BUYER_ID, IDEMPOTENCY_KEY);

        assertEquals(PaymentStatus.CAPTURED, response.status());
        verifyNoInteractions(orderService, sellerBalances, paymentGateway);
    }

    @Test
    void startPaymentWithBalanceStopsBeforeConfirmingOrderOnInsufficientBalance() {
        UUID orderId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        BigDecimal total = new BigDecimal("20.00");

        PayableOrder payableOrder = new PayableOrder(orderId, buyerId, total, Currency.EUR);

        when(paymentRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(orderService.beginPayment(orderId, buyerId, PaymentMethod.BALANCE)).thenReturn(payableOrder);
        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            ReflectionTestUtils.setField(payment, "id", paymentId);
            return payment;
        });
        doThrow(new InsufficientBalanceException("Insufficient balance"))
                .when(sellerBalances).debitForOrder(orderId, buyerId, total, Currency.EUR);

        assertThrows(InsufficientBalanceException.class,
                () -> paymentService.startPaymentWithBalance(orderId, buyerId, idempotencyKey));

        verify(orderService, never()).markPaymentCaptured(any());
        verifyNoInteractions(paymentGateway);
    }

    @Test
    void startPaymentWithBalanceRejectsIdempotencyKeyFromExternalPayment() {
        Payment existingExternal = processingPayment(); // provider = "MOCK"
        when(paymentRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.of(existingExternal));

        assertThrows(IdempotencyKeyException.class,
                () -> paymentService.startPaymentWithBalance(ORDER_ID, BUYER_ID, IDEMPOTENCY_KEY));

        verifyNoInteractions(orderService, sellerBalances, paymentGateway);
    }

    // Capture

    @Test
    void capturingPaymentConfirmsTheOrder() {
        Payment payment = processingPayment();
        when(paymentRepository.findByProviderAndProviderPaymentId("MOCK", PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(payment));

        PaymentResponse result = paymentService.captureMockPayment(PROVIDER_PAYMENT_ID, BUYER_ID);

        assertEquals(PaymentStatus.CAPTURED, result.status());
        verify(orderService).markPaymentCaptured(ORDER_ID);
        verify(orderService, never()).markPaymentFailed(any());
    }

    @Test
    void duplicateCaptureDoesNotTouchTheOrder() {
        Payment payment = processingPayment();
        payment.markCaptured(NOW);
        when(paymentRepository.findByProviderAndProviderPaymentId("MOCK", PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(payment));

        PaymentResponse result = paymentService.captureMockPayment(PROVIDER_PAYMENT_ID, BUYER_ID);

        assertEquals(PaymentStatus.CAPTURED, result.status());
        verifyNoInteractions(orderService);
    }

    @Test
    void captureAfterTheAttemptFailedIsRejectedAndTheOrderIsUntouched() {
        Payment payment = processingPayment();
        payment.markFailed(NOW);
        when(paymentRepository.findByProviderAndProviderPaymentId("MOCK", PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(payment));

        assertThrows(InvalidPaymentTransitionException.class,
                () -> paymentService.captureMockPayment(PROVIDER_PAYMENT_ID, BUYER_ID));

        verifyNoInteractions(orderService);
    }

    // Failure

    @Test
    void failingPaymentTellsTheOrder() {
        Payment payment = processingPayment();
        when(paymentRepository.findByProviderAndProviderPaymentId("MOCK", PROVIDER_PAYMENT_ID))
                .thenReturn(Optional.of(payment));

        PaymentResponse result = paymentService.failMockPayment(PROVIDER_PAYMENT_ID, BUYER_ID);

        assertEquals(PaymentStatus.FAILED, result.status());
        verify(orderService).markPaymentFailed(ORDER_ID);
        verify(orderService, never()).markPaymentCaptured(any());
    }

    // Timeout

    @Test
    void expiringAProcessingPaymentFailsItAndTellsTheOrder() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = processingPaymentExpiringAt(NOW);
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));

        paymentService.expire(paymentId);

        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals(NOW, payment.getCompletedAt());
        verify(orderService).markPaymentFailed(ORDER_ID);
    }

    @Test
    void paymentBeforeItsDeadlineIsNotExpired() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = processingPaymentExpiringAt(NOW.plusSeconds(1));
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));

        paymentService.expire(paymentId);

        assertEquals(PaymentStatus.PROCESSING, payment.getStatus());
        verifyNoInteractions(orderService);
    }

    // Helpers: build each state through real transitions, like OrderFixtures

    private Payment newPayment() {
        return new Payment(ORDER_ID, BUYER_ID, "MOCK",
                new BigDecimal("22.00"), Currency.EUR, IDEMPOTENCY_KEY,
                Instant.parse("2026-08-05T09:00:00Z"));
    }

    private Payment processingPayment() {
        return processingPaymentExpiringAt(NOW.plus(PAYMENT_TIMEOUT));
    }

    private Payment processingPaymentExpiringAt(Instant expiresAt) {
        Payment payment = newPayment();
        payment.startProcessing(PROVIDER_PAYMENT_ID, "/payments/mock/checkout/" + PROVIDER_PAYMENT_ID, expiresAt);
        return payment;
    }
}