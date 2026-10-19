package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.events.PaymentCapturedEvent;
import com.wick66d.gamix_spring.events.PaymentFailedEvent;
import com.wick66d.gamix_spring.global_enums.Currency;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.PayableOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID BUYER_ID = UUID.randomUUID();
    private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentGateway paymentGateway;

    @Mock
    private OrderService orderService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PaymentService paymentService;

    private static final Instant NOW =
            Instant.parse("2026-08-29T09:00:00Z");

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        paymentService = new PaymentService(paymentRepository, paymentGateway, orderService, eventPublisher, fixedClock,
                Duration.ofMinutes(30));
    }

    @Test
    void startPaymentCreatesProviderSessionFromOrder() {
        UUID orderId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        PayableOrder payableOrder = new PayableOrder(orderId, buyerId, new BigDecimal("22.00"), Currency.EUR);

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.empty());

        when(orderService.beginPayment(eq(orderId), eq(buyerId)))
                .thenReturn(payableOrder);

        when(paymentGateway.providerName()).thenReturn("MOCK");

        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);

            ReflectionTestUtils.setField(payment, "id", paymentId);

            return payment;
        });

        when(paymentGateway.createSession(
                any(PaymentGatewayRequest.class)
        )).thenReturn(new PaymentGatewaySession("mock-provider-1",
                "/payments/mock/checkout/mock-provider-1"));

        PaymentResponse paymentResponse = paymentService.startPayment(orderId, buyerId, idempotencyKey);

        assertEquals(paymentId, paymentResponse.paymentId());
        assertEquals(orderId, paymentResponse.orderId());
        assertEquals(PaymentStatus.PROCESSING, paymentResponse.status());
        assertEquals("mock-provider-1", paymentResponse.providerPaymentId());

        verify(orderService).beginPayment(eq(orderId), eq(buyerId));

        verify(paymentGateway).createSession(any(PaymentGatewayRequest.class));
    }

    @Test
    void repeatedIdempotencyKeyReturnsExistingPayment() {
        UUID orderId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID idempotencyKey = UUID.randomUUID();

        Payment existing = new Payment(
                orderId,
                buyerId,
                "MOCK",
                new BigDecimal("22.00"),
                Currency.EUR,
                idempotencyKey,
                Instant.now()
        );

        existing.startProcessing("mock-provider-1",
                "/payments/mock/checkout/mock-provider-1", NOW);

        when(paymentRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.of(existing));

        PaymentResponse response = paymentService.startPayment(orderId, buyerId, idempotencyKey);

        assertEquals(PaymentStatus.PROCESSING, response.status());

        verifyNoInteractions(orderService);

        verify(paymentGateway, never()).createSession(any());
    }

    @Test
    void capturingPaymentPublishesCapturedEvent() {
        Payment payment = processingPayment();

        when(paymentRepository.findByProviderAndProviderPaymentId("MOCK", "mock-provider-1"))
                .thenReturn(Optional.of(payment));

        PaymentResponse result = paymentService.captureMockPayment("mock-provider-1", BUYER_ID);

        assertEquals(PaymentStatus.CAPTURED, result.status());

        ArgumentCaptor<PaymentCapturedEvent> captor = ArgumentCaptor
                .forClass(PaymentCapturedEvent.class);

        verify(eventPublisher).publishEvent(captor.capture());

        assertEquals(ORDER_ID, captor.getValue().orderId());
    }

    @Test
    void failingPaymentPublishesFailedEvent() {
        Payment payment = processingPayment();

        when(paymentRepository.findByProviderAndProviderPaymentId("MOCK", "mock-provider-1"))
                .thenReturn(Optional.of(payment));

        PaymentResponse result = paymentService.failMockPayment("mock-provider-1", BUYER_ID);

        assertEquals(PaymentStatus.FAILED, result.status());

        ArgumentCaptor<PaymentFailedEvent> captor = ArgumentCaptor
                .forClass(PaymentFailedEvent.class);

        verify(eventPublisher).publishEvent(captor.capture());

        verify(eventPublisher, never()).publishEvent(any(PaymentCapturedEvent.class));
    }

    @Test
    void duplicateCaptureDoesNotPublishEvent() {
        Payment payment = processingPayment();

        payment.markCaptured(Instant.now());

        when(paymentRepository.findByProviderAndProviderPaymentId("MOCK", "mock-provider-1"))
                .thenReturn(Optional.of(payment));

        PaymentResponse result = paymentService.captureMockPayment("mock-provider-1", BUYER_ID);

        assertEquals(PaymentStatus.CAPTURED, result.status());

        verifyNoInteractions(eventPublisher);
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
