package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.RefundDecision;
import com.wick66d.gamix_spring.shared.Currency;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
class RefundService implements OrderRefunds {
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final PaymentGateway paymentGateway;
    private final Clock clock;
    private final OrderService orderService;

    RefundService(RefundRepository refundRepository, Clock clock,
                  PaymentRepository paymentRepository, PaymentGateway paymentGateway, OrderService orderService) {
        this.refundRepository = refundRepository;
        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
        this.clock = clock;
        this.orderService = orderService;
    }

    @Override
    @Transactional
    public RefundResponse startRefund(UUID orderId, UUID idempotencyKey, RefundDecision decision) {
        Optional<Refund> existingRefund = findExistingRefund(orderId, idempotencyKey);

        if (existingRefund.isPresent()) {
            return RefundResponse.from(existingRefund.get());
        }

        Payment payment = paymentRepository.findByOrderIdAndStatus(orderId, PaymentStatus.CAPTURED).orElseThrow(
                () -> new PaymentNotFoundException("Payment not found"));


        if (payment.getAmount() == null) {
            throw new RefundNotAllowedException("Refund needs to be valid");
        }

        if (!payment.getCurrency().equals(Currency.DEFAULT) || payment.getAmount().signum() <= 0) {
            throw new RefundNotAllowedException("Refund needs to be positive and match currency");
        }

        orderService.startRefundProcess(orderId, decision);

        return sendRefund(payment, idempotencyKey);
    }

    //    The provider refused the last attempt. The order is still REFUND_PENDING, so only the money part runs again.
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public RefundResponse retryRefund(UUID orderId, UUID idempotencyKey) {
        Optional<Refund> existingRefund = findExistingRefund(orderId, idempotencyKey);

        if (existingRefund.isPresent()) {
            return RefundResponse.from(existingRefund.get());
        }

        //locks the payment, so two retries at the same moment can't both see the failed refund as the last one
        Payment payment = paymentRepository.findByOrderIdAndStatusForUpdate(orderId, PaymentStatus.CAPTURED).orElseThrow(
                () -> new PaymentNotFoundException("Payment not found"));

        Optional<Refund> racedRefund = findExistingRefund(orderId, idempotencyKey);
        if (racedRefund.isPresent()) {
            return RefundResponse.from(racedRefund.get());
        }

        Refund lastRefund = refundRepository.findFirstByOrderIdOrderByCreatedAtDesc(orderId)
                .orElseThrow(() -> new RefundNotFoundException("This order has no refund to retry"));

        if (lastRefund.getStatus() != RefundStatus.FAILED) {
            throw new RefundNotAllowedException("Only a failed refund can be retried");
        }

        return sendRefund(payment, idempotencyKey);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public RefundResponse refundCompletedOrder(UUID orderId, UUID idempotencyKey, UUID adminId, String reason) {
        return startRefund(orderId, idempotencyKey, RefundDecision.afterCompletion(adminId, reason));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public Page<RefundResponse> getFailedRefunds(Pageable pageable) {
        return refundRepository.findLatestByStatus(RefundStatus.FAILED, pageable)
                .map(RefundResponse::from);
    }

    @Transactional(readOnly = true)
    public List<RefundResponse> getOrderRefunds(UUID orderId, UUID buyerId) {
        if (!paymentRepository.existsByOrderIdAndBuyerId(orderId, buyerId)) {
            throw new PaymentNotFoundException("Payment not found");
        }

        return refundRepository.findByOrderIdOrderByCreatedAtDesc(orderId)
                .stream()
                .map(RefundResponse::from)
                .toList();
    }

    @Transactional
    public RefundResponse captureMockRefund(String providerRefundId, UUID buyerId) {
        Refund refund = getProvidedRefund(providerRefundId, "MOCK");

        verifyBuyer(refund, buyerId);

        if (refund.getStatus() == RefundStatus.COMPLETED) {
            return RefundResponse.from(refund);
        }

        Instant refundedAt = clock.instant();

        refund.markCompleted(refundedAt);

        Payment payment = paymentRepository.findByOrderIdAndStatus(refund.getOrderId(), PaymentStatus.CAPTURED).orElseThrow(
                () -> new PaymentNotFoundException("Payment not found"));

        payment.markRefunded(refundedAt);

        orderService.markAsRefunded(refund.getOrderId());

        return RefundResponse.from(refund);
    }

    @Transactional
    public RefundResponse failMockRefund(String providerRefundId, UUID buyerId, String failureReason) {
        Refund refund = getProvidedRefund(providerRefundId, "MOCK");

        verifyBuyer(refund, buyerId);

        if (refund.getStatus() == RefundStatus.FAILED) {
            return RefundResponse.from(refund);
        }

        Instant failedAt = clock.instant();

        refund.markFailed(failureReason, failedAt);

        return RefundResponse.from(refund);
    }

    private RefundResponse sendRefund(Payment payment, UUID idempotencyKey) {
        Instant now = clock.instant();

        Refund refund = new Refund(
                payment.getAmount(),
                payment.getCurrency(),
                payment.getProvider(),
                payment.getOrderId(),
                idempotencyKey,
                now
        );

        refundRepository.saveAndFlush(refund);

        if (payment.getProvider().equals(PaymentService.BALANCE_PROVIDER)) {
            refund.markCompletedImmediately("balance_refund_" + refund.getId(), now);
            payment.markRefunded(now);
            orderService.markAsRefunded(refund.getOrderId());
        } else {
            PaymentGatewayRequest refundGatewayRequest = new PaymentGatewayRequest(
                    refund.getId(),
                    refund.getOrderId(),
                    refund.getAmount(),
                    refund.getCurrency(),
                    "Gamix refund : " + refund.getOrderId()
            );

            PaymentGatewaySession session = paymentGateway.refund(refundGatewayRequest);

            refund.startProcessing(session.providerPaymentId(), now);
        }

        return RefundResponse.from(refund);
    }

    private Optional<Refund> findExistingRefund(UUID orderId, UUID idempotencyKey) {
        Optional<Refund> existingRefund = refundRepository.findByIdempotencyKey(idempotencyKey);

        if (existingRefund.isPresent() && !existingRefund.get().getOrderId().equals(orderId)) {
            throw new IdempotencyKeyException("Idempotency key belongs to another refund");
        }

        return existingRefund;
    }

    private Refund getProvidedRefund(String providedRefundId, String provider) {
        return refundRepository.findByProviderRefundIdAndProvider(providedRefundId, provider).orElseThrow(() ->
                new RefundNotFoundException("Refund hasn't been found"));
    }

    private void verifyBuyer(Refund refund, UUID authenticatedBuyerId) {
        if (!paymentRepository.existsByOrderIdAndBuyerId(refund.getOrderId(), authenticatedBuyerId)) {
            throw new UnauthorizedException("This refund belongs to another buyer");
        }
    }

}
