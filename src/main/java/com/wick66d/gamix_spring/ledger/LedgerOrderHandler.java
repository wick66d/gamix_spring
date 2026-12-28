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
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class LedgerOrderHandler {
    private final LedgerAccountRepository accountRepository;
    private final LedgerPostingRepository postingRepository;
    private final LedgerTransferRepository transferRepository;
    private final Clock clock;

    private record TransferKey(LedgerType from, LedgerType to) {
    }

    public LedgerOrderHandler(LedgerAccountRepository accountRepository, LedgerPostingRepository postingRepository, LedgerTransferRepository transferRepository, Clock clock) {
        this.accountRepository = accountRepository;
        this.postingRepository = postingRepository;
        this.transferRepository = transferRepository;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    public void on(OrderPaidEvent event) {
        if (event.paymentMethod() == null) {
            throw new IllegalStateException("Payment method is required");
        }
        if (event.sellerNet().signum() <= 0 || event.commission().signum() < 0 || event.buyerFee().signum() < 0) {
            throw new IllegalStateException("Invalid fee values");
        }

        BigDecimal totalFee = event.commission().add(event.buyerFee());
        if (event.totalAmount().compareTo(event.sellerNet().add(totalFee)) != 0) {
            throw new IllegalStateException("Invalid fee calculation");
        }

        LedgerType sourceType = (event.paymentMethod() == PaymentMethod.BALANCE)
                ? LedgerType.BALANCE_CLEARING
                : LedgerType.PROVIDER;

        Map<TransferKey, BigDecimal> expected = new HashMap<>();
        expected.put(new TransferKey(sourceType, LedgerType.SELLER_PENDING), event.sellerNet());
        if (totalFee.signum() > 0) {
            expected.put(new TransferKey(sourceType, LedgerType.PLATFORM_PENDING), totalFee);
        }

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

        LedgerAccount sourceAccount = getPlatformAccount(sourceType, event.currency());
        LedgerAccount pendingPlatformAccount = getPlatformAccount(LedgerType.PLATFORM_PENDING, event.currency());
        LedgerAccount pendingSellerAccount = getOrCreateSellerLedgerAccount(LedgerType.SELLER_PENDING, event.sellerId(), event.currency());

        LedgerPosting posting = new LedgerPosting(PostingType.ORDER_PAID, event.orderId(), clock.instant());
        postingRepository.save(posting);

        if (totalFee.signum() > 0) {
            LedgerTransfer transferToPlatform = new LedgerTransfer(sourceAccount, pendingPlatformAccount, posting, totalFee);
            transferRepository.save(transferToPlatform);
        }

        LedgerTransfer transferToSeller = new LedgerTransfer(sourceAccount, pendingSellerAccount, posting, event.sellerNet());
        transferRepository.save(transferToSeller);
    }

    @EventListener
    @Transactional
    public void on(OrderCompletedEvent event) {
        if (event.sellerNet().signum() <= 0 || event.commission().signum() < 0 || event.buyerFee().signum() < 0) {
            throw new IllegalStateException("Invalid fee values");
        }
        if (event.totalAmount().compareTo(event.sellerNet().add(event.commission()).add(event.buyerFee())) != 0) {
            throw new IllegalStateException("Invalid fee calculation");
        }

        Map<TransferKey, BigDecimal> expected = new HashMap<>();
        expected.put(new TransferKey(LedgerType.SELLER_PENDING, LedgerType.SELLER_AVAILABLE), event.sellerNet());
        if (event.commission().signum() > 0) {
            expected.put(new TransferKey(LedgerType.PLATFORM_PENDING, LedgerType.COMMISSION_REVENUE), event.commission());
        }
        if (event.buyerFee().signum() > 0) {
            expected.put(new TransferKey(LedgerType.PLATFORM_PENDING, LedgerType.BUYER_FEE_REVENUE), event.buyerFee());
        }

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
        if (event.paymentMethod() == null) {
            throw new IllegalStateException("Payment method is required");
        }
        if (event.sellerNet().signum() <= 0 || event.commission().signum() < 0 || event.buyerFee().signum() < 0) {
            throw new IllegalStateException("Internal ledger refund error (invalid fee values)");
        }

        BigDecimal totalFee = event.commission().add(event.buyerFee());
        if (event.totalAmount().compareTo(event.sellerNet().add(totalFee)) != 0) {
            throw new IllegalStateException("Invalid fee calculation");
        }

        LedgerType destinationType = (event.paymentMethod() == PaymentMethod.EXTERNAL)
                ? LedgerType.PROVIDER
                : LedgerType.SELLER_AVAILABLE;

        Map<TransferKey, BigDecimal> expected = new HashMap<>();
        if (!event.wasCompleted()) {
            expected.put(new TransferKey(LedgerType.SELLER_PENDING, destinationType), event.sellerNet());
            if (totalFee.signum() > 0) {
                expected.put(new TransferKey(LedgerType.PLATFORM_PENDING, destinationType), totalFee);
            }
        } else {
            expected.put(new TransferKey(LedgerType.SELLER_AVAILABLE, destinationType), event.sellerNet());
            if (event.commission().signum() > 0) {
                expected.put(new TransferKey(LedgerType.COMMISSION_REVENUE, destinationType), event.commission());
            }
            if (event.buyerFee().signum() > 0) {
                expected.put(new TransferKey(LedgerType.BUYER_FEE_REVENUE, destinationType), event.buyerFee());
            }
        }

        Optional<LedgerPosting> existing = postingRepository
                .findByTypeAndReferenceId(PostingType.ORDER_REFUNDED, event.orderId());

        if (existing.isPresent()) {
            if (matchesValues(existing.get(), expected)) {
                return;
            }
            throw new IllegalStateException(
                    "ORDER_REFUNDED for order " + event.orderId() + " already recorded with different values!"
            );
        }

        LedgerAccount toAccount = (event.paymentMethod() == PaymentMethod.EXTERNAL)
                ? getPlatformAccount(LedgerType.PROVIDER, event.currency())
                : findOrThrowSellerLedgerAccount(LedgerType.SELLER_AVAILABLE, event.buyerId(), event.currency());

        LedgerPosting savedPosting = new LedgerPosting(PostingType.ORDER_REFUNDED, event.orderId(), clock.instant());
        postingRepository.save(savedPosting);

        if (!event.wasCompleted()) {
            LedgerAccount fromSellerPending = accountRepository
                    .findByTypeAndOwnerIdAndCurrencyForUpdate(LedgerType.SELLER_PENDING, event.sellerId(), event.currency())
                    .orElseThrow(() -> new IllegalStateException("Internal ledger refund error(seller_pending)"));
            LedgerAccount fromPlatformPending = getPlatformAccount(LedgerType.PLATFORM_PENDING, event.currency());

            transferRepository.save(new LedgerTransfer(fromSellerPending, toAccount, savedPosting, event.sellerNet()));
            if (totalFee.signum() > 0) {
                transferRepository.save(new LedgerTransfer(fromPlatformPending, toAccount, savedPosting, totalFee));
            }
        } else {
            LedgerAccount fromSellerAvailable = accountRepository
                    .findByTypeAndOwnerIdAndCurrencyForUpdate(LedgerType.SELLER_AVAILABLE, event.sellerId(), event.currency())
                    .orElseThrow(() -> new IllegalStateException("Internal ledger refund error(seller_available)"));
            LedgerAccount commissionRevenue = getPlatformAccount(LedgerType.COMMISSION_REVENUE, event.currency());
            LedgerAccount buyerFeeRevenue = getPlatformAccount(LedgerType.BUYER_FEE_REVENUE, event.currency());

            transferRepository.save(new LedgerTransfer(fromSellerAvailable, toAccount, savedPosting, event.sellerNet()));
            if (event.commission().signum() > 0) {
                transferRepository.save(new LedgerTransfer(commissionRevenue, toAccount, savedPosting, event.commission()));
            }
            if (event.buyerFee().signum() > 0) {
                transferRepository.save(new LedgerTransfer(buyerFeeRevenue, toAccount, savedPosting, event.buyerFee()));
            }
        }
    }

    private boolean matchesValues(LedgerPosting posting, Map<TransferKey, BigDecimal> expected) {
        Map<TransferKey, BigDecimal> actual = new HashMap<>();
        for (TransferAmount t : transferRepository.findAmountsByPosting(posting)) {
            actual.merge(new TransferKey(t.getFromType(), t.getToType()), t.getAmount(), BigDecimal::add);
        }
        if (actual.size() != expected.size()) {
            return false;
        }
        for (Map.Entry<TransferKey, BigDecimal> entry : expected.entrySet()) {
            BigDecimal actualAmount = actual.get(entry.getKey());
            if (actualAmount == null || actualAmount.compareTo(entry.getValue()) != 0) {
                return false;
            }
        }
        return true;
    }

    private @NonNull LedgerAccount getPlatformAccount(LedgerType ledgerType, Currency currency) {
        return accountRepository.findByTypeAndOwnerIdAndCurrency(ledgerType, null, currency)
                .orElseThrow(() -> new IllegalStateException("Internal ledger error(getting platform account...)"));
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