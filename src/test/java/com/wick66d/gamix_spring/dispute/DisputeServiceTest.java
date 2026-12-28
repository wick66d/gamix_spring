package com.wick66d.gamix_spring.dispute;

import com.wick66d.gamix_spring.exception.DisputeNotFoundException;
import com.wick66d.gamix_spring.exception.InvalidDisputeDetailsException;
import com.wick66d.gamix_spring.exception.InvalidDisputeTransitionException;
import com.wick66d.gamix_spring.order.DisputedOrder;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.RefundDecision;
import com.wick66d.gamix_spring.payment.OrderRefunds;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DisputeServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");
    private static final Duration RESPONSE_WINDOW = Duration.ofHours(48);
    private static final UUID DISPUTE_ID = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID BUYER_ID = UUID.randomUUID();
    private static final UUID SELLER_ID = UUID.randomUUID();
    private static final UUID ADMIN_ID = UUID.randomUUID();

    @Mock
    private DisputeRepository disputeRepository;
    @Mock
    private OrderService orderService;
    @Mock
    private OrderRefunds orderRefunds;

    private DisputeService serviceAt(Instant now) {
        return new DisputeService(disputeRepository, orderService, orderRefunds, Clock.fixed(now, ZoneOffset.UTC), RESPONSE_WINDOW);
    }

    // Buyer opens

    @Test
    void openDisputeGivesTheSellerTimeToAnswer() {
        when(orderService.startDispute(ORDER_ID, BUYER_ID)).thenReturn(disputedOrder(true, false));
        when(disputeRepository.save(any(Dispute.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DisputeResponse response = serviceAt(NOW).openDispute(ORDER_ID, BUYER_ID, DisputeReason.NOT_RECEIVED, "Nothing arrived");

        assertEquals(DisputeStatus.OPEN, response.status());
        assertEquals(SELLER_ID, response.sellerId());
        assertEquals("Nothing arrived", response.buyerEvidence());
        assertEquals(NOW.plus(RESPONSE_WINDOW), response.sellerResponseDeadline());
        verifyNoInteractions(orderRefunds);
    }

    @Test
    void beingLateIsOnlyAReasonForAnOverdueOrder() {
        when(orderService.startDispute(ORDER_ID, BUYER_ID)).thenReturn(disputedOrder(false, false));

        assertThrows(InvalidDisputeDetailsException.class,
                () -> serviceAt(NOW).openDispute(ORDER_ID, BUYER_ID, DisputeReason.LATE_DELIVERY, "Still waiting"));

        verify(disputeRepository, never()).save(any());

        when(orderService.startDispute(ORDER_ID, BUYER_ID)).thenReturn(disputedOrder(false, true));
        when(disputeRepository.save(any(Dispute.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(DisputeReason.LATE_DELIVERY,
                serviceAt(NOW).openDispute(ORDER_ID, BUYER_ID, DisputeReason.LATE_DELIVERY, "Still waiting").reason());
    }

    // Seller answers

    @Test
    void acceptingRefundsTheBuyer() {
        when(disputeRepository.findByIdAndSellerId(DISPUTE_ID, SELLER_ID)).thenReturn(Optional.of(openDispute()));

        DisputeResponse response = serviceAt(NOW).acceptDispute(DISPUTE_ID, SELLER_ID);

        assertEquals(DisputeStatus.RESOLVED_BUYER, response.status());
        verify(orderRefunds).startRefund(eq(ORDER_ID), any(), eq(RefundDecision.sellerAcceptedDispute(SELLER_ID)));
        verify(orderService, never()).resolveDisputeForSeller(any(), any(), any());
    }

    @Test
    void contestingMovesNoMoney() {
        when(disputeRepository.findByIdAndSellerId(DISPUTE_ID, SELLER_ID)).thenReturn(Optional.of(openDispute()));

        DisputeResponse response = serviceAt(NOW).contestDispute(DISPUTE_ID, SELLER_ID, "Here is the screenshot");

        assertEquals(DisputeStatus.SELLER_CONTESTED, response.status());
        assertEquals("Here is the screenshot", response.sellerResponse());
        verifyNoInteractions(orderRefunds, orderService);
    }

    @Test
    void anotherSellersDisputeIsNotFound() {
        UUID otherSeller = UUID.randomUUID();
        when(disputeRepository.findByIdAndSellerId(DISPUTE_ID, otherSeller)).thenReturn(Optional.empty());

        assertThrows(DisputeNotFoundException.class, () -> serviceAt(NOW).acceptDispute(DISPUTE_ID, otherSeller));
        assertThrows(DisputeNotFoundException.class, () -> serviceAt(NOW).contestDispute(DISPUTE_ID, otherSeller, "Mine"));
        verifyNoInteractions(orderRefunds);
    }

    // Admin decides

    @Test
    void buyerWinningRefundsTheBuyer() {
        when(disputeRepository.findById(DISPUTE_ID)).thenReturn(Optional.of(contestedDispute()));

        serviceAt(NOW).resolveForBuyer(DISPUTE_ID, ADMIN_ID, "The key was already used");

        verify(orderRefunds).startRefund(eq(ORDER_ID), any(),
                eq(RefundDecision.buyerWonDispute(ADMIN_ID, "The key was already used")));
    }

    @Test
    void sellerWinningCompletesTheOrderInsteadOfRefunding() {
        when(disputeRepository.findById(DISPUTE_ID)).thenReturn(Optional.of(contestedDispute()));

        DisputeResponse response = serviceAt(NOW).resolveForSeller(DISPUTE_ID, ADMIN_ID, "The trade is proven");

        assertEquals(DisputeStatus.RESOLVED_SELLER, response.status());
        verify(orderService).resolveDisputeForSeller(ORDER_ID, ADMIN_ID, "The trade is proven");
        verifyNoInteractions(orderRefunds);
    }

    @Test
    void decidingTwiceMovesMoneyOnce() {
        when(disputeRepository.findById(DISPUTE_ID)).thenReturn(Optional.of(contestedDispute()));
        DisputeService service = serviceAt(NOW);
        service.resolveForBuyer(DISPUTE_ID, ADMIN_ID, "note");

        assertThrows(InvalidDisputeTransitionException.class, () -> service.resolveForBuyer(DISPUTE_ID, ADMIN_ID, "note"));
        assertThrows(InvalidDisputeTransitionException.class, () -> service.resolveForSeller(DISPUTE_ID, ADMIN_ID, "note"));

        verify(orderRefunds, times(1)).startRefund(any(), any(), any());
        verifyNoInteractions(orderService);
    }

    // Deadline job

    @Test
    void unansweredDisputeRefundsTheBuyerWithAKeyThatNeverChanges() {
        Instant deadline = NOW.plus(RESPONSE_WINDOW);
        when(disputeRepository.findById(DISPUTE_ID)).thenReturn(Optional.of(openDispute()), Optional.of(openDispute()));

        serviceAt(deadline).closeUnanswered(DISPUTE_ID);
        serviceAt(deadline).closeUnanswered(DISPUTE_ID);

        ArgumentCaptor<UUID> keys = ArgumentCaptor.forClass(UUID.class);
        verify(orderRefunds, times(2)).startRefund(eq(ORDER_ID), keys.capture(), eq(RefundDecision.sellerDidNotAnswerDispute()));
        assertEquals(keys.getAllValues().getFirst(), keys.getAllValues().getLast());
    }

    @Test
    void jobSkipsADisputeTheSellerAnsweredInTheMeantime() {
        Dispute contested = contestedDispute();
        when(disputeRepository.findById(DISPUTE_ID)).thenReturn(Optional.of(contested));

        assertDoesNotThrow(() -> serviceAt(NOW.plus(RESPONSE_WINDOW)).closeUnanswered(DISPUTE_ID));

        assertEquals(DisputeStatus.SELLER_CONTESTED, contested.getStatus());
        verifyNoInteractions(orderRefunds);
    }

    private static DisputedOrder disputedOrder(boolean delivered, boolean overdue) {
        return new DisputedOrder(ORDER_ID, BUYER_ID, SELLER_ID, delivered, overdue);
    }

    private static Dispute openDispute() {
        Dispute dispute = new Dispute(ORDER_ID, BUYER_ID, SELLER_ID, DisputeReason.NOT_RECEIVED, "Nothing arrived",
                NOW.plus(RESPONSE_WINDOW), NOW);
        ReflectionTestUtils.setField(dispute, "id", DISPUTE_ID);
        return dispute;
    }

    private static Dispute contestedDispute() {
        Dispute dispute = openDispute();
        dispute.contestBySeller("Here is the screenshot", NOW);
        return dispute;
    }
}
