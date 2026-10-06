package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.events.PaymentCapturedEvent;
import com.wick66d.gamix_spring.events.PaymentFailedEvent;
import com.wick66d.gamix_spring.exception.PaymentNotFoundException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.PayableOrder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
class PaymentService {
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final OrderService orderService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;


    PaymentService(PaymentRepository paymentRepository, PaymentGateway paymentGateway, OrderService orderService, ApplicationEventPublisher eventPublisher, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
        this.orderService = orderService;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public PaymentResponse startPayment(UUID orderId, UUID buyerId, UUID idempotencyKey) {
        Payment existingPayment = paymentRepository.findByIdempotencyKey(idempotencyKey).orElse(null);

        if (existingPayment != null) {
            validateExistingPayment(existingPayment, orderId, buyerId);

            return PaymentResponse.from(existingPayment);
        }

        Instant now = clock.instant();

        PayableOrder order = orderService.beginPayment(orderId, buyerId, now);

        Payment payment = new Payment(
                order.orderId(),
                order.buyerId(),
                paymentGateway.providerName(),
                order.totalAmount(),
                order.currency(),
                idempotencyKey,
                now
        );

        paymentRepository.saveAndFlush(payment);

        PaymentGatewayRequest gatewayRequest = new PaymentGatewayRequest(
                payment.getId(),
                payment.getOrderId(),
                payment.getAmount(),
                payment.getCurrency(),
                "Gamix order : " + payment.getOrderId()
        );

        PaymentGatewaySession session = paymentGateway.createSession(gatewayRequest);

        payment.startProcessing(session.providerPaymentId(), session.checkoutUrl());

        return PaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getMockCheckout(String providerPaymentId, UUID buyerId) {
        Payment payment = getProvidedPayment("MOCK", providerPaymentId);

        verifyBuyer(payment, buyerId);

        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse captureMockPayment(String providerPaymentId, UUID buyerId) {
        Payment payment = getProvidedPayment("MOCK", providerPaymentId);

        verifyBuyer(payment, buyerId);

        if (payment.getStatus() == PaymentStatus.CAPTURED) {
            return PaymentResponse.from(payment);
        }

        Instant capturedAt = clock.instant();

        payment.markCaptured(capturedAt);

        eventPublisher.publishEvent(new PaymentCapturedEvent(payment.getId(), payment.getOrderId(), capturedAt));

        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse failMockPayment(String providerPaymentId, UUID buyerId) {
        Payment payment = getProvidedPayment("MOCK", providerPaymentId);

        verifyBuyer(payment, buyerId);

        if (payment.getStatus() == PaymentStatus.FAILED) {
            return PaymentResponse.from(payment);
        }

        Instant failedAt = clock.instant();

        payment.markFailed(failedAt);

        eventPublisher.publishEvent(new PaymentFailedEvent(payment.getId(), payment.getOrderId(), failedAt));


        return PaymentResponse.from(payment);
    }

    private Payment getProvidedPayment(String provider, String providedPaymentId) {
        return paymentRepository.findByProviderAndProviderPaymentId(provider, providedPaymentId).orElseThrow(() -> new PaymentNotFoundException("Payment hasn't been found"));
    }

    private void verifyBuyer(Payment payment, UUID authenticatedBuyerId) {
        if (!payment.getBuyerId().equals(authenticatedBuyerId)) {
            throw new UnauthorizedException("This payment belongs to another buyer");
        }
    }

    private void validateExistingPayment(Payment payment, UUID requestedOrderId, UUID authenticatedBuyerId) {
        boolean sameOrder = payment.getOrderId().equals(requestedOrderId);

        boolean sameBuyer = payment.getBuyerId().equals(authenticatedBuyerId);

        if (!sameOrder || !sameBuyer) {
            throw new IllegalStateException("Idempotency key belongs to another payment");
        }
    }
}
