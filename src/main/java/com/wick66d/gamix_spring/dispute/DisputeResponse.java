package com.wick66d.gamix_spring.dispute;

import java.time.Instant;
import java.util.UUID;

public record DisputeResponse(UUID id, UUID orderId, UUID buyerId, UUID sellerId, DisputeStatus status, DisputeReason reason,
                              String buyerEvidence, String sellerResponse, Instant sellerResponseDeadline,
                              String resolutionNote, Instant createdAt, Instant resolvedAt) {
    public static DisputeResponse from(Dispute dispute) {
        return new DisputeResponse(dispute.getId(), dispute.getOrderId(), dispute.getBuyerId(), dispute.getSellerId(),
                dispute.getStatus(), dispute.getReason(), dispute.getBuyerEvidence(), dispute.getSellerResponse(),
                dispute.getSellerResponseDeadline(), dispute.getResolutionNote(), dispute.getCreatedAt(), dispute.getResolvedAt());
    }
}
