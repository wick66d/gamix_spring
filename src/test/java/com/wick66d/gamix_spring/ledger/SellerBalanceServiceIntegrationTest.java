package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.exception.InsufficientBalanceException;
import com.wick66d.gamix_spring.exception.InvalidPaymentTransitionException;
import com.wick66d.gamix_spring.exception.PayoutNotAllowedException;
import com.wick66d.gamix_spring.order.OrderCompletedEvent;
import com.wick66d.gamix_spring.order.OrderPaidEvent;
import com.wick66d.gamix_spring.order.PaymentMethod;
import com.wick66d.gamix_spring.payout.Payout;
import com.wick66d.gamix_spring.payout.PayoutRepository;
import com.wick66d.gamix_spring.shared.Currency;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
public class SellerBalanceServiceIntegrationTest {
    private static final UUID SELLER_ID = UUID.randomUUID();
    private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();
    private static final String PROVIDER_PAYOUT_ID = "mock-provider-1";
    private static final BigDecimal AMOUNT = new BigDecimal("10.00");
    private static final Instant NOW = Instant.parse("2026-12-06T09:00:00Z");
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");
    @Autowired
    private LedgerPostingRepository postingRepository;
    @Autowired
    private LedgerTransferRepository transferRepository;
    @Autowired
    private LedgerAccountRepository accountRepository;
    @Autowired
    private ApplicationEventPublisher events;
    @Autowired
    private PayoutRepository payoutRepository;

    @Autowired
    private SellerBalances sellerBalances;
    Payout payout;
    UUID orderId;
    LedgerAccount payoutPendingAccount;

    @Transactional
    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(orderId, SELLER_ID, PaymentMethod.EXTERNAL, Currency.EUR,
                new BigDecimal("49.00"), new BigDecimal("29.00"), new BigDecimal("20.00"), new BigDecimal("0.00")));
        events.publishEvent(new OrderCompletedEvent(orderId, SELLER_ID, Currency.EUR,
                new BigDecimal("49.00"), new BigDecimal("29.00"), new BigDecimal("20.00"), new BigDecimal("0.00")));

        payout = new Payout(AMOUNT, SELLER_ID, Currency.DEFAULT, PROVIDER_PAYOUT_ID, IDEMPOTENCY_KEY, NOW);
        payoutPendingAccount = new LedgerAccount(LedgerType.SELLER_PAYOUT_PENDING, SELLER_ID, Currency.DEFAULT);
        payoutRepository.saveAndFlush(payout);
        accountRepository.saveAndFlush(payoutPendingAccount);

    }

    @Test
    void holdTransfersToPayoutPendingAndSavesPosting() {
        sellerBalances.hold(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);

        LedgerAccount sellerAvailable = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_AVAILABLE, SELLER_ID, Currency.DEFAULT).orElseThrow();

        LedgerAccount payoutPending = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_PAYOUT_PENDING, SELLER_ID, Currency.DEFAULT).orElseThrow();

        assertEquals(new BigDecimal("19.00"), transferRepository.balanceOf(sellerAvailable));
        assertEquals(new BigDecimal("10.00"), transferRepository.balanceOf(payoutPending));

        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_PENDING, payout.getId()));
    }

    @Test
    void debitForOrderTransfersToBalancePaymentAndSavesPosting() {
        sellerBalances.debitForOrder(orderId, SELLER_ID, AMOUNT, Currency.DEFAULT);

        LedgerAccount sellerAvailable = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_AVAILABLE, SELLER_ID, Currency.DEFAULT).orElseThrow();

        LedgerAccount balanceClearing = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.BALANCE_CLEARING, null, Currency.DEFAULT).orElseThrow();

        assertEquals(new BigDecimal("19.00"), transferRepository.balanceOf(sellerAvailable));
        assertEquals(AMOUNT, transferRepository.balanceOf(balanceClearing));

        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.BALANCE_PAYMENT, orderId));
    }

    @Test
    void debitForOrderAboveAvailableBalanceThrows() {
        assertThrows(InsufficientBalanceException.class, () -> sellerBalances.debitForOrder(orderId, SELLER_ID, new BigDecimal("100.00"), Currency.DEFAULT));

        LedgerAccount sellerAvailable = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_AVAILABLE, SELLER_ID, Currency.DEFAULT).orElseThrow();

        assertEquals(new BigDecimal("29.00"), transferRepository.balanceOf(sellerAvailable));
        assertEquals(0, BigDecimal.ZERO.compareTo(transferRepository.balanceOf
                (accountRepository.findByTypeAndOwnerIdAndCurrency(LedgerType.BALANCE_CLEARING, null, Currency.DEFAULT).orElseThrow())));
        assertFalse(postingRepository.existsByTypeAndReferenceId(PostingType.BALANCE_PAYMENT, orderId));
    }

    @Test
    void debitForOrderNoSellerAvailableAccountThrows() {
        assertThrows(InsufficientBalanceException.class, () -> sellerBalances.debitForOrder(orderId, UUID.randomUUID(), new BigDecimal("100.00"), Currency.DEFAULT));

        assertEquals(0, BigDecimal.ZERO.compareTo(transferRepository.balanceOf
                (accountRepository.findByTypeAndOwnerIdAndCurrency(LedgerType.BALANCE_CLEARING, null, Currency.DEFAULT).orElseThrow())));
        assertFalse(postingRepository.existsByTypeAndReferenceId(PostingType.BALANCE_PAYMENT, orderId));
    }

    @Test
    void debitForOrderDuplicateOrderIdThrows() {
        sellerBalances.debitForOrder(orderId, SELLER_ID, AMOUNT, Currency.DEFAULT);

        LedgerAccount sellerAvailable = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_AVAILABLE, SELLER_ID, Currency.DEFAULT).orElseThrow();

        LedgerAccount balanceClearing = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.BALANCE_CLEARING, null, Currency.DEFAULT).orElseThrow();

        assertEquals(new BigDecimal("19.00"), transferRepository.balanceOf(sellerAvailable));
        assertEquals(AMOUNT, transferRepository.balanceOf(balanceClearing));

        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.BALANCE_PAYMENT, orderId));

        assertThrows(InvalidPaymentTransitionException.class, () -> sellerBalances.debitForOrder(orderId, SELLER_ID, AMOUNT, Currency.DEFAULT));

        assertEquals(3L, postingRepository.countByReferenceId(orderId)); //two in beforeeach one in debitForOrder
    }

    @Test
    void settleTransfersToProviderAndSavesPosting() {
        LedgerAccount provider = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.PROVIDER, null, Currency.DEFAULT).orElseThrow();
        BigDecimal providerBefore = transferRepository.balanceOf(provider);

        sellerBalances.hold(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);
        sellerBalances.settle(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);

        LedgerAccount payoutPending = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_PAYOUT_PENDING, SELLER_ID, Currency.DEFAULT).orElseThrow();


        assertEquals(0, BigDecimal.ZERO.compareTo(transferRepository.balanceOf(payoutPending)));
        assertEquals(0, providerBefore.add(AMOUNT).compareTo(transferRepository.balanceOf(provider)));

        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_COMPLETE, payout.getId()));
    }

    @Test
    void releaseTransfersBackToSellerAvailableAndRecordsPosting() {
        LedgerAccount sellerAvailable = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_AVAILABLE, SELLER_ID, Currency.DEFAULT).orElseThrow();
        BigDecimal sellerAvailableBefore = transferRepository.balanceOf(sellerAvailable);

        sellerBalances.hold(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);
        sellerBalances.release(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);

        LedgerAccount payoutPending = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_PAYOUT_PENDING, SELLER_ID, Currency.DEFAULT).orElseThrow();

        assertEquals(0, BigDecimal.ZERO.compareTo(transferRepository.balanceOf(payoutPending)));
        assertEquals(0, sellerAvailableBefore.compareTo(transferRepository.balanceOf(sellerAvailable)));

        assertTrue(postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_FAILED, payout.getId()));
    }

    @Test
    void holdAboveAvailableBalanceThrowsAndLeavesBalancesUnchanged() {
        BigDecimal tooMuch = new BigDecimal("30.00");

        assertThrows(InsufficientBalanceException.class,
                () -> sellerBalances.hold(payout.getId(), tooMuch, SELLER_ID, Currency.DEFAULT));

        LedgerAccount sellerAvailable = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_AVAILABLE, SELLER_ID, Currency.DEFAULT).orElseThrow();
        LedgerAccount payoutPending = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_PAYOUT_PENDING, SELLER_ID, Currency.DEFAULT).orElseThrow();

        assertEquals(0, new BigDecimal("29.00").compareTo(transferRepository.balanceOf(sellerAvailable)));
        assertEquals(0, BigDecimal.ZERO.compareTo(transferRepository.balanceOf(payoutPending)));
        assertFalse(postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_PENDING, payout.getId()));
    }

    @Test
    void holdForSellerWithNoAvailableAccountThrows() {
        UUID unknownSeller = UUID.randomUUID();
        UUID otherPayoutId = UUID.randomUUID();

        assertThrows(InsufficientBalanceException.class,
                () -> sellerBalances.hold(otherPayoutId, AMOUNT, unknownSeller, Currency.DEFAULT));

        assertFalse(postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_PENDING, otherPayoutId));
    }

    @Test
    void duplicateSettleIsRejectedAndDoesNotTransferTwice() {
        LedgerAccount provider = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.PROVIDER, null, Currency.DEFAULT).orElseThrow();
        BigDecimal providerBefore = transferRepository.balanceOf(provider);

        sellerBalances.hold(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);
        sellerBalances.settle(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);

        assertThrows(PayoutNotAllowedException.class,
                () -> sellerBalances.settle(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT));

        LedgerAccount payoutPending = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_PAYOUT_PENDING, SELLER_ID, Currency.DEFAULT).orElseThrow();

        assertEquals(0, BigDecimal.ZERO.compareTo(transferRepository.balanceOf(payoutPending)));
        assertEquals(0, providerBefore.add(AMOUNT).compareTo(transferRepository.balanceOf(provider)));
    }

    @Test
    void duplicateReleaseIsRejectedAndDoesNotRefundTwice() {
        LedgerAccount sellerAvailable = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_AVAILABLE, SELLER_ID, Currency.DEFAULT).orElseThrow();
        BigDecimal sellerAvailableBefore = transferRepository.balanceOf(sellerAvailable);

        sellerBalances.hold(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);
        sellerBalances.release(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);

        assertThrows(PayoutNotAllowedException.class,
                () -> sellerBalances.release(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT));

        LedgerAccount payoutPending = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_PAYOUT_PENDING, SELLER_ID, Currency.DEFAULT).orElseThrow();

        assertEquals(0, BigDecimal.ZERO.compareTo(transferRepository.balanceOf(payoutPending)));
        assertEquals(0, sellerAvailableBefore.compareTo(transferRepository.balanceOf(sellerAvailable)));
    }

    @Test
    void releaseAfterSettleIsRejected() {
        LedgerAccount sellerAvailable = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_AVAILABLE, SELLER_ID, Currency.DEFAULT).orElseThrow();
        BigDecimal sellerAvailableBefore = transferRepository.balanceOf(sellerAvailable);

        sellerBalances.hold(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);
        sellerBalances.settle(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);

        assertThrows(PayoutNotAllowedException.class,
                () -> sellerBalances.release(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT));

        assertEquals(0, sellerAvailableBefore.subtract(AMOUNT).compareTo(transferRepository.balanceOf(sellerAvailable)));
        assertFalse(postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_FAILED, payout.getId()));
    }

    @Test
    void settleAfterReleaseIsRejected() {
        LedgerAccount provider = accountRepository
                .findByTypeAndOwnerIdAndCurrency(LedgerType.PROVIDER, null, Currency.DEFAULT).orElseThrow();
        BigDecimal providerBefore = transferRepository.balanceOf(provider);

        sellerBalances.hold(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);
        sellerBalances.release(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT);

        assertThrows(PayoutNotAllowedException.class,
                () -> sellerBalances.settle(payout.getId(), AMOUNT, SELLER_ID, Currency.DEFAULT));

        assertEquals(0, providerBefore.compareTo(transferRepository.balanceOf(provider)));
        assertFalse(postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_COMPLETE, payout.getId()));
    }
}
