package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.IdempotencyKeyException;
import com.wick66d.gamix_spring.exception.PaymentNotFoundException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.ledger.SellerBalances;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.PayableOrder;
import com.wick66d.gamix_spring.order.PaymentMethod;
import com.wick66d.gamix_spring.seller.SellerEligibility;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
class PaymentService {
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final OrderService orderService;
    private final Clock clock;
    private final Duration paymentTimeout;
    private final SellerBalances sellerBalances;

    private static final String BALANCE_PROVIDER = "BALANCE";
    private final SellerEligibility sellerEligibility;


    PaymentService(PaymentRepository paymentRepository, PaymentGateway paymentGateway, OrderService orderService, Clock clock,
                   @Value("${gamix.payments.timeout:PT30M}") Duration paymentTimeout, SellerBalances sellerBalances, SellerEligibility sellerEligibility) {
        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
        this.orderService = orderService;
        this.clock = clock;
        this.paymentTimeout = paymentTimeout;
        this.sellerBalances = sellerBalances;
        this.sellerEligibility = sellerEligibility;
    }

    @Transactional
    public PaymentResponse startPayment(UUID orderId, UUID buyerId, UUID idempotencyKey) {
        Payment existingPayment = paymentRepository.findByIdempotencyKey(idempotencyKey).orElse(null);

        if (existingPayment != null) {
            validateExistingPayment(existingPayment, existingPayment.getProvider(), orderId, buyerId);

            return PaymentResponse.from(existingPayment);
        }

        Instant now = clock.instant();

        PayableOrder order = orderService.beginPayment(orderId, buyerId, PaymentMethod.EXTERNAL);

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

        payment.startProcessing(session.providerPaymentId(), session.checkoutUrl(), now.plus(paymentTimeout));

        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse startPaymentWithBalance(UUID orderId, UUID buyerId, UUID idempotencyKey) {
        sellerEligibility.requireVerifiedSeller(buyerId);

        Payment existingPayment = paymentRepository.findByIdempotencyKey(idempotencyKey).orElse(null);

        if (existingPayment != null) {
            validateExistingPayment(existingPayment, BALANCE_PROVIDER, orderId, buyerId);

            return PaymentResponse.from(existingPayment);
        }

        Instant now = clock.instant();

        PayableOrder order = orderService.beginPayment(orderId, buyerId, PaymentMethod.BALANCE);

        Payment payment = new Payment(
                order.orderId(),
                order.buyerId(),
                BALANCE_PROVIDER,
                order.totalAmount(),
                order.currency(),
                idempotencyKey,
                now
        );

        paymentRepository.saveAndFlush(payment);

        sellerBalances.debitForOrder(orderId, buyerId, order.totalAmount(), order.currency());
        payment.markCapturedImmediately("balance_" + payment.getId(), now);

        orderService.markPaymentCaptured(order.orderId());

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

        payment.markCaptured(capturedAt);                                   // the payment's own rule first
        orderService.markPaymentCaptured(payment.getOrderId()); // then tell the order

        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse failMockPayment(String providerPaymentId, UUID buyerId) {
        Payment payment = getProvidedPayment("MOCK", providerPaymentId);

        verifyBuyer(payment, buyerId);

        if (payment.getStatus() == PaymentStatus.FAILED) {
            return PaymentResponse.from(payment);
        }

        payment.markFailed(clock.instant());
        orderService.markPaymentFailed(payment.getOrderId());

        return PaymentResponse.from(payment);
    }

    @Transactional
    public void expire(UUID paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException("The specified payment hasn't been found"));

        Instant now = clock.instant();

        if (!payment.canExpireAt(now)) {
            return;
        }

        payment.markFailed(now);
        orderService.markPaymentFailed(payment.getOrderId());
    }


    public List<UUID> findExpiredProcessingPayments() {
        Instant now = clock.instant();
        return this.paymentRepository.findTop100ByStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(PaymentStatus.PROCESSING, now)
                .stream()
                .map(Payment::getId)
                .toList();
    }

    private Payment getProvidedPayment(String provider, String providedPaymentId) {
        return paymentRepository.findByProviderAndProviderPaymentId(provider, providedPaymentId).orElseThrow(() -> new PaymentNotFoundException("Payment hasn't been found"));
    }

    private void verifyBuyer(Payment payment, UUID authenticatedBuyerId) {
        if (!payment.getBuyerId().equals(authenticatedBuyerId)) {
            throw new UnauthorizedException("This payment belongs to another buyer");
        }
    }

    private void validateExistingPayment(Payment payment, String provider, UUID requestedOrderId, UUID authenticatedBuyerId) {
        boolean sameOrder = payment.getOrderId().equals(requestedOrderId);
        boolean sameProvider = payment.getProvider().equals(provider);
        boolean sameBuyer = payment.getBuyerId().equals(authenticatedBuyerId);

        if (!sameOrder || !sameBuyer || !sameProvider) {
            throw new IdempotencyKeyException("Idempotency key belongs to another payment");
        }
    }
}
