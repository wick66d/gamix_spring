package com.wick66d.gamix_spring.dispute;

import com.wick66d.gamix_spring.exception.DisputeNotFoundException;
import com.wick66d.gamix_spring.exception.InvalidDisputeDetailsException;
import com.wick66d.gamix_spring.order.DisputedOrder;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.RefundDecision;
import com.wick66d.gamix_spring.payment.OrderRefunds;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
class DisputeService {
    private final DisputeRepository disputeRepository;
    private final OrderService orderService;
    private final OrderRefunds orderRefunds;
    private final Clock clock;
    private final Duration sellerResponseWindow;

    DisputeService(DisputeRepository disputeRepository, OrderService orderService, OrderRefunds orderRefunds, Clock clock,
                   @Value("${gamix.disputes.seller-response-window:48h}") Duration sellerResponseWindow) {
        this.disputeRepository = disputeRepository;
        this.orderService = orderService;
        this.orderRefunds = orderRefunds;
        this.clock = clock;
        this.sellerResponseWindow = sellerResponseWindow;
    }

    //BUYER METHODS

    @Transactional
    public DisputeResponse openDispute(UUID orderId, UUID buyerId, DisputeReason reason, String evidence) {
        Instant now = clock.instant();

        DisputedOrder order = orderService.startDispute(orderId, buyerId);

        //throwing here also rolls back the order's move to DISPUTED
        if (reason == DisputeReason.LATE_DELIVERY && !order.overdue()) {
            throw new InvalidDisputeDetailsException("Only an order past its delivery deadline can be disputed for being late");
        }

        Dispute dispute = new Dispute(order.orderId(), order.buyerId(), order.sellerId(), reason, evidence,
                now.plus(sellerResponseWindow), now);

        return DisputeResponse.from(disputeRepository.save(dispute));
    }

    @Transactional(readOnly = true)
    public DisputeResponse getOrderDispute(UUID orderId, UUID userId) {
        return disputeRepository.findByOrderIdForParticipant(orderId, userId)
                .map(DisputeResponse::from)
                .orElseThrow(() -> new DisputeNotFoundException("This order has no dispute"));
    }

    //SELLER METHODS

    @Transactional(readOnly = true)
    public Page<DisputeResponse> getSellerDisputes(UUID sellerId, DisputeStatus status, Pageable pageable) {
        return disputeRepository.findBySellerIdAndStatusOrderByCreatedAtAsc(sellerId, status, pageable)
                .map(DisputeResponse::from);
    }

    @Transactional
    public DisputeResponse acceptDispute(UUID disputeId, UUID sellerId) {
        Dispute dispute = getSellerDispute(disputeId, sellerId);

        dispute.acceptBySeller(clock.instant());
        startRefund(dispute, RefundDecision.sellerAcceptedDispute(sellerId));

        return DisputeResponse.from(dispute);
    }

    @Transactional
    public DisputeResponse contestDispute(UUID disputeId, UUID sellerId, String sellerResponse) {
        Dispute dispute = getSellerDispute(disputeId, sellerId);

        dispute.contestBySeller(sellerResponse, clock.instant());

        return DisputeResponse.from(dispute);
    }

    //ADMIN METHODS

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public Page<DisputeResponse> getDisputes(DisputeStatus status, Pageable pageable) {
        return disputeRepository.findByStatusOrderByCreatedAtAsc(status, pageable)
                .map(DisputeResponse::from);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public DisputeResponse resolveForBuyer(UUID disputeId, UUID adminId, String note) {
        Dispute dispute = getDispute(disputeId);

        dispute.resolveForBuyer(adminId, note, clock.instant());
        startRefund(dispute, RefundDecision.buyerWonDispute(adminId, note));

        return DisputeResponse.from(dispute);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public DisputeResponse resolveForSeller(UUID disputeId, UUID adminId, String note) {
        Dispute dispute = getDispute(disputeId);

        dispute.resolveForSeller(adminId, note, clock.instant());
        orderService.resolveDisputeForSeller(dispute.getOrderId(), adminId, note);

        return DisputeResponse.from(dispute);
    }

    //DisputeDeadlineJob.java METHODS

    @Transactional(readOnly = true)
    public List<UUID> findUnansweredDisputes() {
        return disputeRepository.findTop100ByStatusAndSellerResponseDeadlineLessThanEqualOrderBySellerResponseDeadlineAsc(
                        DisputeStatus.OPEN, clock.instant())
                .stream()
                .map(Dispute::getId)
                .toList();
    }

    @Transactional
    public void closeUnanswered(UUID disputeId) {
        Dispute dispute = getDispute(disputeId);
        Instant now = clock.instant();

        if (!dispute.isUnansweredAt(now)) {
            return;
        }

        dispute.closeUnanswered(now);
        startRefund(dispute, RefundDecision.sellerDidNotAnswerDispute());
    }

    private void startRefund(Dispute dispute, RefundDecision decision) {
        //the key comes from the dispute, so a repeated call finds the first refund instead of starting a second one
        UUID key = UUID.nameUUIDFromBytes(("dispute-refund:" + dispute.getId()).getBytes(StandardCharsets.UTF_8));

        orderRefunds.startRefund(dispute.getOrderId(), key, decision);
    }

    private Dispute getDispute(UUID disputeId) {
        return disputeRepository.findById(disputeId)
                .orElseThrow(() -> new DisputeNotFoundException("The specified dispute hasn't been found"));
    }

    private Dispute getSellerDispute(UUID disputeId, UUID sellerId) {
        return disputeRepository.findByIdAndSellerId(disputeId, sellerId)
                .orElseThrow(() -> new DisputeNotFoundException("The specified dispute hasn't been found"));
    }
}
