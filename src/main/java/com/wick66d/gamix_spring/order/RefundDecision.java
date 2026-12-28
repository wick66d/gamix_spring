package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.InvalidOrderDetailsException;
import com.wick66d.gamix_spring.exception.InvalidOrderTransitionException;

import java.util.UUID;

/**
 * Who decided to refund an order, and why. There is one factory per allowed path, and each path starts from
 * exactly one order status, so nobody can refund a disputed order without the dispute being decided first.
 */
public record RefundDecision(OrderStatus from, OrderActorType actorType, UUID actorId, String reason) {
    public RefundDecision {
        if (from != OrderStatus.CONFIRMED && from != OrderStatus.DISPUTED && from != OrderStatus.COMPLETED) {
            throw new InvalidOrderTransitionException("Refunds may only start from CONFIRMED, DISPUTED, or COMPLETED");
        }
        if (actorType == null) {
            throw new InvalidOrderDetailsException("Refund actor type is required");
        }
    }

    public static RefundDecision sellerDidNotStart() {
        return new RefundDecision(OrderStatus.CONFIRMED, OrderActorType.SYSTEM, null,
                "Seller did not start the order in time");
    }

    public static RefundDecision sellerAcceptedDispute(UUID sellerId) {
        return new RefundDecision(OrderStatus.DISPUTED, OrderActorType.SELLER, sellerId,
                "Seller accepted the dispute");
    }

    public static RefundDecision sellerDidNotAnswerDispute() {
        return new RefundDecision(OrderStatus.DISPUTED, OrderActorType.SYSTEM, null,
                "Seller did not answer the dispute in time");
    }

    public static RefundDecision buyerWonDispute(UUID adminId, String note) {
        return new RefundDecision(OrderStatus.DISPUTED, OrderActorType.ADMIN, adminId, note);
    }

    //    chargebacks and accounts pulled back after the seller was already paid
    public static RefundDecision afterCompletion(UUID adminId, String note) {
        return new RefundDecision(OrderStatus.COMPLETED, OrderActorType.ADMIN, adminId, note);
    }
}
