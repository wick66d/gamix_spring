package com.wick66d.gamix_spring.dispute;

import com.wick66d.gamix_spring.exception.InvalidDisputeTransitionException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DisputeTest {
    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");
    private static final Instant DEADLINE = NOW.plus(Duration.ofHours(48));
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID BUYER_ID = UUID.randomUUID();
    private static final UUID SELLER_ID = UUID.randomUUID();
    private static final UUID ADMIN_ID = UUID.randomUUID();

    // OPEN

    @Test
    void newDisputeIsOpenAndWaitsForTheSeller() {
        Dispute dispute = openDispute();

        assertEquals(DisputeStatus.OPEN, dispute.getStatus());
        assertEquals(DEADLINE, dispute.getSellerResponseDeadline());
        assertNull(dispute.getResolvedAt());
    }

    @Test
    void sellerCanAcceptAnOpenDispute() {
        Dispute dispute = openDispute();

        dispute.acceptBySeller(NOW.plusSeconds(60));

        assertEquals(DisputeStatus.RESOLVED_BUYER, dispute.getStatus());
        assertEquals(SELLER_ID, dispute.getResolvedBy());
        assertEquals(NOW.plusSeconds(60), dispute.getResolvedAt());
    }

    @Test
    void sellerCanAcceptAfterTheDeadlineToo() {
        Dispute dispute = openDispute();

        dispute.acceptBySeller(DEADLINE.plusSeconds(1));

        assertEquals(DisputeStatus.RESOLVED_BUYER, dispute.getStatus());
    }

    @Test
    void sellerCanContestBeforeTheDeadline() {
        Dispute dispute = openDispute();

        dispute.contestBySeller("Here is the trade screenshot", DEADLINE.minusSeconds(1));

        assertEquals(DisputeStatus.SELLER_CONTESTED, dispute.getStatus());
        assertEquals("Here is the trade screenshot", dispute.getSellerResponse());
        assertNull(dispute.getResolvedAt());
    }

    @Test
    void sellerCannotContestOnceTheDeadlineIsReached() {
        Dispute dispute = openDispute();

        assertThrows(InvalidDisputeTransitionException.class, () -> dispute.contestBySeller("Too late", DEADLINE));

        assertEquals(DisputeStatus.OPEN, dispute.getStatus());
        assertNull(dispute.getSellerResponse());
    }

    @Test
    void unansweredDisputeIsClosedForTheBuyerAtTheDeadline() {
        Dispute dispute = openDispute();
        assertThrows(InvalidDisputeTransitionException.class, () -> dispute.closeUnanswered(DEADLINE.minusSeconds(1)));

        dispute.closeUnanswered(DEADLINE);

        assertEquals(DisputeStatus.RESOLVED_BUYER, dispute.getStatus());
        assertNull(dispute.getResolvedBy());   // nobody decided it
        assertEquals(DEADLINE, dispute.getResolvedAt());
    }

    @Test
    void adminCannotDecideBeforeTheSellerAnswered() {
        Dispute dispute = openDispute();

        assertThrows(InvalidDisputeTransitionException.class, () -> dispute.resolveForBuyer(ADMIN_ID, "note", NOW));
        assertThrows(InvalidDisputeTransitionException.class, () -> dispute.resolveForSeller(ADMIN_ID, "note", NOW));
    }

    // SELLER_CONTESTED

    @Test
    void adminCanDecideAContestedDisputeForTheBuyer() {
        Dispute dispute = contestedDispute();

        dispute.resolveForBuyer(ADMIN_ID, "The key was already used", NOW);

        assertEquals(DisputeStatus.RESOLVED_BUYER, dispute.getStatus());
        assertEquals(ADMIN_ID, dispute.getResolvedBy());
        assertEquals("The key was already used", dispute.getResolutionNote());
    }

    @Test
    void adminCanDecideAContestedDisputeForTheSeller() {
        Dispute dispute = contestedDispute();

        dispute.resolveForSeller(ADMIN_ID, "The trade is on the screenshot", NOW);

        assertEquals(DisputeStatus.RESOLVED_SELLER, dispute.getStatus());
        assertEquals(ADMIN_ID, dispute.getResolvedBy());
    }

    @Test
    void contestedDisputeIsOutOfTheSellersAndTheJobsHands() {
        Dispute dispute = contestedDispute();

        assertThrows(InvalidDisputeTransitionException.class, () -> dispute.acceptBySeller(NOW));
        assertThrows(InvalidDisputeTransitionException.class, () -> dispute.contestBySeller("Again", NOW));
        assertThrows(InvalidDisputeTransitionException.class, () -> dispute.closeUnanswered(DEADLINE.plusSeconds(1)));
        assertFalse(dispute.isUnansweredAt(DEADLINE.plusSeconds(1)));
    }

    // RESOLVED

    @Test
    void resolvedDisputeIsFinal() {
        Dispute accepted = openDispute();
        accepted.acceptBySeller(NOW);
        Dispute wonBySeller = contestedDispute();
        wonBySeller.resolveForSeller(ADMIN_ID, "note", NOW);

        for (Dispute dispute : new Dispute[]{accepted, wonBySeller}) {
            DisputeStatus before = dispute.getStatus();

            assertThrows(InvalidDisputeTransitionException.class, () -> dispute.acceptBySeller(NOW));
            assertThrows(InvalidDisputeTransitionException.class, () -> dispute.contestBySeller("Again", NOW));
            assertThrows(InvalidDisputeTransitionException.class, () -> dispute.closeUnanswered(DEADLINE));
            assertThrows(InvalidDisputeTransitionException.class, () -> dispute.resolveForBuyer(ADMIN_ID, "note", NOW));
            assertThrows(InvalidDisputeTransitionException.class, () -> dispute.resolveForSeller(ADMIN_ID, "note", NOW));

            assertEquals(before, dispute.getStatus());
        }
    }

    private static Dispute openDispute() {
        return new Dispute(ORDER_ID, BUYER_ID, SELLER_ID, DisputeReason.NOT_RECEIVED, "Nothing arrived", DEADLINE, NOW);
    }

    private static Dispute contestedDispute() {
        Dispute dispute = openDispute();
        dispute.contestBySeller("Here is the trade screenshot", NOW);
        return dispute;
    }
}
