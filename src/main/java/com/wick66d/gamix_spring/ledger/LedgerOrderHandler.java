package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.order.OrderCompletedEvent;
import com.wick66d.gamix_spring.order.OrderPaidEvent;
import com.wick66d.gamix_spring.order.OrderRefundedEvent;
import com.wick66d.gamix_spring.order.PaymentMethod;
import com.wick66d.gamix_spring.shared.Currency;
import org.jspecify.annotations.NonNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class LedgerOrderHandler {
    private final LedgerAccountRepository accountRepository;
    private final LedgerPostingRepository postingRepository;
    private final LedgerTransferRepository transferRepository;
    private final Clock clock;

    public LedgerOrderHandler(LedgerAccountRepository accountRepository, LedgerPostingRepository postingRepository, LedgerTransferRepository transferRepository, Clock clock) {
        this.accountRepository = accountRepository;
        this.postingRepository = postingRepository;
        this.transferRepository = transferRepository;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    public void on(OrderPaidEvent event) {
        BigDecimal totalFee = event.commission().add(event.buyerFee());
        if (event.totalAmount().compareTo(event.sellerNet().add(totalFee)) != 0) {
            throw new IllegalStateException("Invalid fee calculation");
        }

        Map<LedgerType, BigDecimal> expected = Map.of(
                LedgerType.SELLER_PENDING, event.sellerNet(),
                LedgerType.PLATFORM_PENDING, totalFee
        );

        Optional<LedgerPosting> existing = postingRepository
                .findByTypeAndReferenceId(PostingType.ORDER_PAID, event.orderId());

        if (existing.isPresent()) {
            if (matchesValues(existing.get(), expected)) {
                return;
            }
            throw new IllegalStateException(
                    "ORDER_PAID for order " + event.orderId() + " already recorded with different values!"
            );
        }

        LedgerType sourceType = (event.paymentMethod() == PaymentMethod.BALANCE) ? LedgerType.BALANCE_CLEARING : LedgerType.PROVIDER;
        LedgerAccount sourceAccount = getPlatformAccount(sourceType, event.currency());

        LedgerAccount pendingPlatformAccount = getPlatformAccount(LedgerType.PLATFORM_PENDING, event.currency());
        LedgerAccount pendingSellerAccount = getOrCreateSellerLedgerAccount(LedgerType.SELLER_PENDING, event.sellerId(), event.currency());

        LedgerPosting posting = new LedgerPosting(PostingType.ORDER_PAID, event.orderId(), clock.instant());
        postingRepository.save(posting);

        if (totalFee.signum() > 0) {
            LedgerTransfer transferToPlatform = new LedgerTransfer(sourceAccount, pendingPlatformAccount, posting, totalFee);
            transferRepository.save(transferToPlatform);
        }

        if (event.sellerNet().signum() > 0) {
            LedgerTransfer transferToSeller = new LedgerTransfer(sourceAccount, pendingSellerAccount, posting, event.sellerNet());
            transferRepository.save(transferToSeller);
        }
    }


    @EventListener
    @Transactional
    public void on(OrderCompletedEvent event) {
        Map<LedgerType, BigDecimal> expected = Map.of(
                LedgerType.SELLER_AVAILABLE, event.sellerNet(),
                LedgerType.COMMISSION_REVENUE, event.commission(),
                LedgerType.BUYER_FEE_REVENUE, event.buyerFee()
        );

        Optional<LedgerPosting> existing = postingRepository
                .findByTypeAndReferenceId(PostingType.ORDER_COMPLETED, event.orderId());

        if (existing.isPresent()) {
            if (matchesValues(existing.get(), expected)) {
                return;
            }
            throw new IllegalStateException(
                    "ORDER_COMPLETED for order " + event.orderId() + " already recorded with different values!"
            );
        }

        LedgerAccount pendingSellerAccount = findOrThrowSellerLedgerAccount(LedgerType.SELLER_PENDING, event.sellerId(), event.currency());
        LedgerAccount availableSellerAccount = getOrCreateSellerLedgerAccount(LedgerType.SELLER_AVAILABLE, event.sellerId(), event.currency());

        LedgerAccount pendingPlatformAccount = getPlatformAccount(LedgerType.PLATFORM_PENDING, event.currency());
        LedgerAccount buyerFeeRevenuePlatformAccount = getPlatformAccount(LedgerType.BUYER_FEE_REVENUE, event.currency());
        LedgerAccount commissionRevenuePlatformAccount = getPlatformAccount(LedgerType.COMMISSION_REVENUE, event.currency());

        LedgerPosting posting = new LedgerPosting(PostingType.ORDER_COMPLETED, event.orderId(), clock.instant());
        postingRepository.save(posting);

        if (event.buyerFee().signum() > 0) {
            LedgerTransfer transferBuyerFeeToPlatform = new LedgerTransfer(pendingPlatformAccount, buyerFeeRevenuePlatformAccount, posting, event.buyerFee());
            transferRepository.save(transferBuyerFeeToPlatform);
        }

        if (event.commission().signum() > 0) {
            LedgerTransfer transferCommissionToPlatform = new LedgerTransfer(pendingPlatformAccount, commissionRevenuePlatformAccount, posting, event.commission());
            transferRepository.save(transferCommissionToPlatform);
        }

        LedgerTransfer transferToSeller = new LedgerTransfer(pendingSellerAccount, availableSellerAccount, posting, event.sellerNet());
        transferRepository.save(transferToSeller);

    }

    @EventListener
    @Transactional
    public void on(OrderRefundedEvent event) {
        Map<LedgerType, BigDecimal> expected = Map.of(
                LedgerType.SELLER_AVAILABLE, event.sellerNet(),
                LedgerType.COMMISSION_REVENUE, event.commission(),
                LedgerType.BUYER_FEE_REVENUE, event.buyerFee()
        );

        Optional<LedgerPosting> existing = postingRepository.findByTypeAndReferenceId(PostingType.ORDER_REFUNDED, event.orderId());

        if (existing.isPresent()) {
            if (matchesValues(existing.get(), expected)) {
                return;
            }
            throw new IllegalStateException(
                    "ORDER_REFUNDED for order " + event.orderId() + " already recorded with different values!"
            );
        }

        LedgerPosting savedPosting = new LedgerPosting(PostingType.ORDER_REFUNDED, event.orderId(), clock.instant());
        postingRepository.save(savedPosting);


        if (!event.wasCompleted()) {
            if (event.sellerNet().compareTo(new BigDecimal("0.00")) > 0) {
                LedgerAccount fromSellerPending = accountRepository.findByTypeAndOwnerIdAndCurrencyForUpdate(LedgerType.SELLER_PENDING, event.sellerId(), event.currency())
                        .orElseThrow(() -> new IllegalStateException("Internal ledger refund error(seller_pending)"));

                LedgerTransfer sellerTransfer;
                LedgerTransfer platformTransfer;
                if (event.paymentMethod() == PaymentMethod.EXTERNAL) {
                    LedgerAccount toAccount = getPlatformAccount(LedgerType.PROVIDER, event.currency());
                    LedgerAccount fromPlatformFee = getPlatformAccount(LedgerType.PLATFORM_PENDING, event.currency());

                    sellerTransfer = new LedgerTransfer(fromSellerPending, toAccount, savedPosting, event.sellerNet());
                    platformTransfer = new LedgerTransfer(fromPlatformFee, toAccount, savedPosting, event.commission().add(event.buyerFee()));
                    transferRepository.save(platformTransfer);
                } else {
                    LedgerAccount toBuyer = findOrThrowSellerLedgerAccount(LedgerType.SELLER_AVAILABLE, event.buyerId(), event.currency());
                    sellerTransfer = new LedgerTransfer(fromSellerPending, toBuyer, savedPosting, event.sellerNet());
                }
                transferRepository.save(sellerTransfer);
            } else throw new IllegalStateException("Internal ledger refund error (seller net is negative)");
        } else {
            if (event.sellerNet().compareTo(new BigDecimal("0.00")) > 0) {
                LedgerAccount fromSellerAvailable = accountRepository.findByTypeAndOwnerIdAndCurrencyForUpdate(LedgerType.SELLER_AVAILABLE, event.sellerId(), event.currency())
                        .orElseThrow(() -> new IllegalStateException("Internal ledger refund error(seller_available)"));

                if (event.paymentMethod() == PaymentMethod.EXTERNAL) {

                    LedgerAccount toProvider = getPlatformAccount(LedgerType.PROVIDER, event.currency());
                    LedgerAccount commisionRevenue = getPlatformAccount(LedgerType.COMMISSION_REVENUE, event.currency());
                    LedgerAccount buyerFeeRevenue = getPlatformAccount(LedgerType.BUYER_FEE_REVENUE, event.currency());

                    LedgerTransfer commisionToProvider = new LedgerTransfer(commisionRevenue, toProvider, savedPosting, event.commission());
                    LedgerTransfer buyerFeeToProvider = new LedgerTransfer(buyerFeeRevenue, toProvider, savedPosting, event.buyerFee());
                    LedgerTransfer fromSellerToProvider = new LedgerTransfer(fromSellerAvailable, toProvider, savedPosting, event.sellerNet());

                    transferRepository.save(commisionToProvider);
                    transferRepository.save(buyerFeeToProvider);
                    transferRepository.save(fromSellerToProvider);
                } else {
                    LedgerAccount buyerBalance = findOrThrowSellerLedgerAccount(LedgerType.SELLER_AVAILABLE, event.buyerId(), event.currency());
                    LedgerTransfer toBuyerBalance = new LedgerTransfer(fromSellerAvailable, buyerBalance, savedPosting, event.sellerNet());

                    transferRepository.save(toBuyerBalance);
                }
            } else throw new IllegalStateException("Internal ledger refund error (seller net is negative)");
        }
    }

    private boolean matchesValues(LedgerPosting posting, Map<LedgerType, BigDecimal> expected) {
        Map<LedgerType, BigDecimal> actual = new EnumMap<>(LedgerType.class);
        for (TransferAmount transfer : transferRepository.findAmountsByPosting(posting)) {
            actual.merge(transfer.getToType(), transfer.getAmount(), BigDecimal::add);
        }

        for (Map.Entry<LedgerType, BigDecimal> entry : expected.entrySet()) {
            BigDecimal actualAmount = actual.getOrDefault(entry.getKey(), BigDecimal.ZERO);
            if (actualAmount.compareTo(entry.getValue()) != 0) {
                return false;
            }
        }

        return true;
    }

    private @NonNull LedgerAccount getPlatformAccount(LedgerType ledgerType, Currency currency) {
        return accountRepository.findByTypeAndOwnerIdAndCurrency(ledgerType, null, currency)
                .orElseThrow(() -> new IllegalStateException("Internal ledger error"));
    }

    private @NonNull LedgerAccount getOrCreateSellerLedgerAccount(LedgerType ledgerType, UUID sellerId, Currency currency) {
        return accountRepository.findByTypeAndOwnerIdAndCurrency(ledgerType, sellerId, currency)
                .orElseGet(() -> {
                    accountRepository.insertIfMissing(ledgerType.name(), sellerId, currency.name());

                    return accountRepository.findByTypeAndOwnerIdAndCurrency(ledgerType, sellerId, currency).orElseThrow();
                });
    }

    private @NonNull LedgerAccount findOrThrowSellerLedgerAccount(LedgerType ledgerType, UUID sellerId, Currency currency) {
        return accountRepository.findByTypeAndOwnerIdAndCurrency(ledgerType, sellerId, currency)
                .orElseThrow(() -> new IllegalStateException("Seller ledger account not found"));
    }


}
