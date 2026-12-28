package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.exception.InsufficientBalanceException;
import com.wick66d.gamix_spring.order.OrderCompletedEvent;
import com.wick66d.gamix_spring.order.OrderPaidEvent;
import com.wick66d.gamix_spring.order.OrderRefundedEvent;
import com.wick66d.gamix_spring.order.PaymentMethod;
import com.wick66d.gamix_spring.shared.Currency;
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
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
class LedgerInvariantIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private SellerBalances sellerBalances;

    @Autowired
    private LedgerAccountRepository accountRepository;

    @Autowired
    private LedgerPostingRepository postingRepository;

    @Autowired
    private LedgerTransferRepository transferRepository;

    @Test
    void allAccountsSumToZeroAndEscrowMatchesUnfinishedOrders() {
        UUID seller1 = UUID.randomUUID();
        UUID seller2 = UUID.randomUUID();

        // Order 1: paid, NOT completed yet (remains in escrow = 49.00)
        UUID unfinishedOrder = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(unfinishedOrder, seller1, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00")));

        // Order 2: paid + completed, seller gets 90.00eur and
        // seller settles a payout of 50.00 leaving 40.00 in SELLER_AVAILABLE
        UUID completedOrder1 = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(completedOrder1, seller1, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderCompletedEvent(completedOrder1, seller1, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));

        UUID settledPayout = UUID.randomUUID();
        sellerBalances.hold(settledPayout, new BigDecimal("50.00"), seller1, Currency.DEFAULT);
        sellerBalances.settle(settledPayout, new BigDecimal("50.00"), seller1, Currency.DEFAULT);

        // Order 3: paid + completed seller has 52.00eur in SELLER_AVAILABLE,
        // seller has one failed payout and one still pending : 52 - 30 = 22.00eur in SELLER_AVAILABLE and 30 in PAYOUT_PENDING
        UUID completedOrder2 = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(completedOrder2, seller2, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("60.00"), new BigDecimal("52.00"), new BigDecimal("6.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderCompletedEvent(completedOrder2, seller2, Currency.DEFAULT,
                new BigDecimal("60.00"), new BigDecimal("52.00"), new BigDecimal("6.00"), new BigDecimal("2.00")));

        UUID failedPayout = UUID.randomUUID();
        sellerBalances.hold(failedPayout, new BigDecimal("20.00"), seller2, Currency.DEFAULT);
        sellerBalances.release(failedPayout, new BigDecimal("20.00"), seller2, Currency.DEFAULT);

        UUID pendingPayout = UUID.randomUUID();
        sellerBalances.hold(pendingPayout, new BigDecimal("30.00"), seller2, Currency.DEFAULT);

        // Invariant 1: Every euro in the double-entry ledger sums to 0.00
        BigDecimal totalLedgerSum = accountRepository.findAll().stream()
                .map(transferRepository::balanceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, BigDecimal.ZERO.compareTo(totalLedgerSum));

        // Invariant 2: Total escrow (SELLER_PENDING + PLATFORM_PENDING) equals paid unfinished orders (49.00)
        BigDecimal totalEscrow = accountRepository.findAll().stream()
                .filter(acc -> acc.getType() == LedgerType.SELLER_PENDING || acc.getType() == LedgerType.PLATFORM_PENDING)
                .map(transferRepository::balanceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, new BigDecimal("49.00").compareTo(totalEscrow));
    }

    @Test
    void allRefundAccountsSumToZero() {
        UUID seller1 = UUID.randomUUID();
        UUID buyer1 = UUID.randomUUID();

        UUID seller2 = UUID.randomUUID();
        UUID buyer2 = UUID.randomUUID();

        UUID seller3 = UUID.randomUUID();
        UUID buyer3 = UUID.randomUUID();

        UUID seller4 = UUID.randomUUID();
        UUID buyer4 = UUID.randomUUID();

        // Order 1: paid (EXTERNAL), refunded before completion
        UUID unfinishedOrder1 = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(unfinishedOrder1, seller1, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderRefundedEvent(unfinishedOrder1, buyer1, seller1, PaymentMethod.EXTERNAL, false, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00")));

        // Order 2: paid + completed (EXTERNAL), refunded after completion
        UUID completedOrder1 = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(completedOrder1, seller2, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderCompletedEvent(completedOrder1, seller2, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderRefundedEvent(completedOrder1, buyer2, seller2, PaymentMethod.EXTERNAL, true, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));

        // Order 3: paid (BALANCE), refunded before completion
        UUID unfinishedOrder2 = UUID.randomUUID();
        giveSellerAvailableBalance(buyer3, new BigDecimal("60.00"));
        sellerBalances.debitForOrder(unfinishedOrder2, buyer3, new BigDecimal("30.00"), Currency.DEFAULT);
        events.publishEvent(new OrderPaidEvent(unfinishedOrder2, seller3, PaymentMethod.BALANCE, Currency.DEFAULT,
                new BigDecimal("30.00"), new BigDecimal("23.00"), new BigDecimal("7.00"), new BigDecimal("0.00")));
        events.publishEvent(new OrderRefundedEvent(unfinishedOrder2, buyer3, seller3, PaymentMethod.BALANCE, false, Currency.DEFAULT,
                new BigDecimal("30.00"), new BigDecimal("23.00"), new BigDecimal("7.00"), new BigDecimal("0.00")));

        // Order 4: paid + completed (BALANCE), refunded after completion
        UUID completedOrder2 = UUID.randomUUID();
        giveSellerAvailableBalance(buyer4, new BigDecimal("120.00"));
        sellerBalances.debitForOrder(completedOrder2, buyer4, new BigDecimal("100.00"), Currency.DEFAULT);
        events.publishEvent(new OrderPaidEvent(completedOrder2, seller4, PaymentMethod.BALANCE, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("92.00"), new BigDecimal("8.00"), new BigDecimal("0.00")));
        events.publishEvent(new OrderCompletedEvent(completedOrder2, seller4, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("92.00"), new BigDecimal("8.00"), new BigDecimal("0.00")));
        events.publishEvent(new OrderRefundedEvent(completedOrder2, buyer4, seller4, PaymentMethod.BALANCE, true, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("92.00"), new BigDecimal("8.00"), new BigDecimal("0.00")));

        // Every refunded seller ends at 0.00
        for (UUID seller : new UUID[]{seller1, seller2, seller3, seller4}) {
            assertEquals(0, BigDecimal.ZERO.compareTo(getAccountBalance(LedgerType.SELLER_AVAILABLE, seller, Currency.DEFAULT)));
            assertEquals(0, BigDecimal.ZERO.compareTo(getAccountBalance(LedgerType.SELLER_PENDING, seller, Currency.DEFAULT)));
        }

        // Balance buyers are restored to their exact starting balances
        assertEquals(0, new BigDecimal("60.00").compareTo(getAccountBalance(LedgerType.SELLER_AVAILABLE, buyer3, Currency.DEFAULT)));
        assertEquals(0, new BigDecimal("120.00").compareTo(getAccountBalance(LedgerType.SELLER_AVAILABLE, buyer4, Currency.DEFAULT)));

        // BALANCE_CLEARING and BUYER_FEE_REVENUE are 0.00; COMMISSION_REVENUE only holds the two 5.00 setup orders
        assertEquals(0, BigDecimal.ZERO.compareTo(getAccountBalance(LedgerType.BALANCE_CLEARING, null, Currency.DEFAULT)));
        assertEquals(0, BigDecimal.ZERO.compareTo(getAccountBalance(LedgerType.BUYER_FEE_REVENUE, null, Currency.DEFAULT)));
        assertEquals(0, new BigDecimal("10.00").compareTo(getAccountBalance(LedgerType.COMMISSION_REVENUE, null, Currency.DEFAULT)));

        // Invariant 1: Every euro in the double-entry ledger sums to 0.00
        BigDecimal totalLedgerSum = accountRepository.findAll().stream()
                .map(transferRepository::balanceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, BigDecimal.ZERO.compareTo(totalLedgerSum));

        // Invariant 2: Total escrow (SELLER_PENDING + PLATFORM_PENDING) is 0.00
        BigDecimal totalEscrow = accountRepository.findAll().stream()
                .filter(acc -> acc.getType() == LedgerType.SELLER_PENDING || acc.getType() == LedgerType.PLATFORM_PENDING)
                .map(transferRepository::balanceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, BigDecimal.ZERO.compareTo(totalEscrow));
    }

    @Test
    void postReleaseClawbackDrivesSellerNegativeAndBlocksPayoutAndBalanceSpend() {
        UUID seller = UUID.randomUUID();
        UUID buyer = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        // Order paid + completed -> seller earns 90.00
        events.publishEvent(new OrderPaidEvent(orderId, seller, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderCompletedEvent(orderId, seller, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));

        // Seller withdraws all 90.00 before the refund/chargeback arrives
        UUID payoutId = UUID.randomUUID();
        sellerBalances.hold(payoutId, new BigDecimal("90.00"), seller, Currency.DEFAULT);
        sellerBalances.settle(payoutId, new BigDecimal("90.00"), seller, Currency.DEFAULT);

        // Post-completion refund clawback
        events.publishEvent(new OrderRefundedEvent(orderId, buyer, seller, PaymentMethod.EXTERNAL, true, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));

        assertEquals(0, new BigDecimal("-90.00").compareTo(
                getAccountBalance(LedgerType.SELLER_AVAILABLE, seller, Currency.DEFAULT)));

        BigDecimal totalLedgerSum = accountRepository.findAll().stream()
                .map(transferRepository::balanceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, BigDecimal.ZERO.compareTo(totalLedgerSum));

        // Debt blocks both payouts and spending balance
        assertThrows(InsufficientBalanceException.class,
                () -> sellerBalances.hold(UUID.randomUUID(), new BigDecimal("1.00"), seller, Currency.DEFAULT));
        assertThrows(InsufficientBalanceException.class,
                () -> sellerBalances.debitForOrder(UUID.randomUUID(), seller, new BigDecimal("1.00"), Currency.DEFAULT));
    }

    @Test
    void duplicateOrderRefundedEventIsIdempotentAndRejectsDifferentAmounts() {
        UUID seller = UUID.randomUUID();
        UUID buyer = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        events.publishEvent(new OrderPaidEvent(orderId, seller, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00")));

        OrderRefundedEvent refund = new OrderRefundedEvent(orderId, buyer, seller, PaymentMethod.EXTERNAL, false, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00"));

        events.publishEvent(refund);
        events.publishEvent(refund); // duplicate delivery

        assertEquals(2L, postingRepository.countByReferenceId(orderId)); // 1 ORDER_PAID + 1 ORDER_REFUNDED
        assertEquals(0, BigDecimal.ZERO.compareTo(getAccountBalance(LedgerType.SELLER_PENDING, seller, Currency.DEFAULT)));

        BigDecimal totalLedgerSum = accountRepository.findAll().stream()
                .map(transferRepository::balanceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, BigDecimal.ZERO.compareTo(totalLedgerSum));

        OrderRefundedEvent conflictingRefund = new OrderRefundedEvent(orderId, buyer, seller, PaymentMethod.EXTERNAL, false, Currency.DEFAULT,
                new BigDecimal("48.00"), new BigDecimal("39.00"), new BigDecimal("7.00"), new BigDecimal("2.00"));
        assertThrows(IllegalStateException.class, () -> events.publishEvent(conflictingRefund));
    }

    private UUID giveSellerAvailableBalance(UUID sellerId, BigDecimal sellerNet) {
        UUID orderId = UUID.randomUUID();
        BigDecimal commission = new BigDecimal("5.00");
        BigDecimal total = sellerNet.add(commission);

        events.publishEvent(new OrderPaidEvent(orderId, sellerId, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                total, sellerNet, commission, BigDecimal.ZERO));
        events.publishEvent(new OrderCompletedEvent(orderId, sellerId, Currency.DEFAULT,
                total, sellerNet, commission, BigDecimal.ZERO));
        return sellerId;
    }

    private BigDecimal getAccountBalance(LedgerType type, UUID sellerId, Currency currency) {
        Optional<LedgerAccount> account = accountRepository.findByTypeAndOwnerIdAndCurrency(type, sellerId, currency);

        if (account.isPresent()) {
            return transferRepository.balanceOf(account.get());
        } else return BigDecimal.ZERO;
    }
}