package com.wick66d.gamix_spring.dispute;

import com.wick66d.gamix_spring.exception.InvalidDisputeTransitionException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "disputes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Dispute {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, updatable = false, unique = true)
    private UUID orderId;
    @Column(nullable = false, updatable = false)
    private UUID buyerId;
    @Column(nullable = false, updatable = false)
    private UUID sellerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DisputeStatus status;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private DisputeReason reason;

    @Column(nullable = false, updatable = false, length = 2000)
    private String buyerEvidence;
    @Column(length = 2000)
    private String sellerResponse;
    @Column(nullable = false, updatable = false)
    private Instant sellerResponseDeadline;

    //    the seller who accepted or the admin who decided, null when the seller let the deadline pass
    private UUID resolvedBy;
    @Column(length = 1000)
    private String resolutionNote;

    private Instant createdAt;
    private Instant resolvedAt;

    @Version
    private Long version;

    public Dispute(UUID orderId, UUID buyerId, UUID sellerId, DisputeReason reason, String buyerEvidence,
                   Instant sellerResponseDeadline, Instant now) {
        this.orderId = orderId;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.status = DisputeStatus.OPEN;
        this.reason = reason;
        this.buyerEvidence = buyerEvidence;
        this.sellerResponseDeadline = sellerResponseDeadline;
        this.createdAt = now;
    }

    //    allowed after the deadline too: it leads to the same refund the job would start
    public void acceptBySeller(Instant now) {
        requireStatus(DisputeStatus.OPEN);

        resolve(DisputeStatus.RESOLVED_BUYER, sellerId, "Seller accepted the dispute", now);
    }

    public void contestBySeller(String sellerResponse, Instant now) {
        requireStatus(DisputeStatus.OPEN);

        if (!sellerResponseDeadline.isAfter(now)) {
            throw new InvalidDisputeTransitionException("The deadline to answer this dispute has passed");
        }

        this.status = DisputeStatus.SELLER_CONTESTED;
        this.sellerResponse = sellerResponse;
    }

    public void closeUnanswered(Instant now) {
        if (!isUnansweredAt(now)) {
            throw new InvalidDisputeTransitionException("The seller can still answer this dispute");
        }

        resolve(DisputeStatus.RESOLVED_BUYER, null, "Seller did not answer in time", now);
    }

    public void resolveForBuyer(UUID adminId, String note, Instant now) {
        requireStatus(DisputeStatus.SELLER_CONTESTED);

        resolve(DisputeStatus.RESOLVED_BUYER, adminId, note, now);
    }

    public void resolveForSeller(UUID adminId, String note, Instant now) {
        requireStatus(DisputeStatus.SELLER_CONTESTED);

        resolve(DisputeStatus.RESOLVED_SELLER, adminId, note, now);
    }

    public boolean isUnansweredAt(Instant now) {
        return status == DisputeStatus.OPEN && !sellerResponseDeadline.isAfter(now);
    }

    private void resolve(DisputeStatus outcome, UUID resolvedBy, String note, Instant now) {
        this.status = outcome;
        this.resolvedBy = resolvedBy;
        this.resolutionNote = note;
        this.resolvedAt = now;
    }

    private void requireStatus(DisputeStatus expected) {
        if (status != expected) {
            throw new InvalidDisputeTransitionException("Expected dispute status " + expected + " but was " + status);
        }
    }
}
