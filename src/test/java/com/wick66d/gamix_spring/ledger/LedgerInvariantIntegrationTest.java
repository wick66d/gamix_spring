package com.wick66d.gamix_spring.ledger;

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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    private LedgerTransferRepository transferRepository;

    @Test
    void allAccountsSumToZeroAndEscrowMatchesUnfinishedOrders() {
        UUID seller1 = UUID.randomUUID();
        UUID seller2 = UUID.randomUUID();

        // Order 1: paid, NOT completed yet (remains in escrow = 49.00)
        UUID unfinishedOrder = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(unfinishedOrder, seller1, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00")));

        // Order 2: paid + completed, seller settles a payout
        UUID completedOrder1 = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(completedOrder1, seller1, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderCompletedEvent(completedOrder1, seller1, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));

        UUID settledPayout = UUID.randomUUID();
        sellerBalances.hold(settledPayout, new BigDecimal("50.00"), seller1, Currency.DEFAULT);
        sellerBalances.settle(settledPayout, new BigDecimal("50.00"), seller1, Currency.DEFAULT);

        // Order 3: paid + completed, seller has one failed payout and one still pending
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


        // Order 1: paid(EXTERNAL), BUT refunded!
        UUID unfinishedOrder1 = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(unfinishedOrder1, seller1, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderRefundedEvent(unfinishedOrder1, buyer1, seller1, PaymentMethod.EXTERNAL, false, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00")));


        // Order 2: paid + completed(EXTERNAL), but REFUNDED!
        UUID completedOrder1 = UUID.randomUUID();
        events.publishEvent(new OrderPaidEvent(completedOrder1, seller2, PaymentMethod.EXTERNAL, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderCompletedEvent(completedOrder1, seller2, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderRefundedEvent(completedOrder1, buyer2, seller2, PaymentMethod.EXTERNAL, true, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));

        // Order 3: paid(BALANCE), BUT refunded!
        UUID unfinishedOrder2 = UUID.randomUUID();
        giveSellerAvailableBalance(buyer3, new BigDecimal("60.00"));
        events.publishEvent(new OrderPaidEvent(unfinishedOrder2, seller3, PaymentMethod.BALANCE, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderRefundedEvent(unfinishedOrder2, buyer3, seller3, PaymentMethod.BALANCE, false, Currency.DEFAULT,
                new BigDecimal("49.00"), new BigDecimal("40.00"), new BigDecimal("7.00"), new BigDecimal("2.00")));

        // Order 4: paid + completed(BALANCE), BUT refunded!
        UUID completedOrder2 = UUID.randomUUID();
        giveSellerAvailableBalance(buyer4, new BigDecimal("60.00"));
        events.publishEvent(new OrderPaidEvent(completedOrder2, seller4, PaymentMethod.BALANCE, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderCompletedEvent(completedOrder2, seller4, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));
        events.publishEvent(new OrderRefundedEvent(completedOrder2, buyer4, seller4, PaymentMethod.BALANCE, true, Currency.DEFAULT,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("8.00"), new BigDecimal("2.00")));


        // Invariant 1: Every euro in the double-entry ledger sums to 0.00
        BigDecimal totalLedgerSum = accountRepository.findAll().stream()
                .map(transferRepository::balanceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, BigDecimal.ZERO.compareTo(totalLedgerSum));

        // Invariant 2: For completed external payments, refund from seller balance
        BigDecimal totalEscrow = accountRepository.findAll().stream()
                .filter(acc -> acc.getType() == LedgerType.SELLER_AVAILABLE || acc.getType() == LedgerType.PLATFORM_PENDING)
                .map(transferRepository::balanceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("5.00"), totalEscrow);
//        assertEquals(0, BigDecimal.ZERO.compareTo(totalEscrow));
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
}