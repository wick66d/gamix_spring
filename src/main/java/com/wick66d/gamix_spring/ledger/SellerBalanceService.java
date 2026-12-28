package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.exception.InsufficientBalanceException;
import com.wick66d.gamix_spring.exception.InvalidPaymentTransitionException;
import com.wick66d.gamix_spring.exception.PayoutNotAllowedException;
import com.wick66d.gamix_spring.exception.SellerNotFoundException;
import com.wick66d.gamix_spring.shared.Currency;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;

@Service
@Transactional
class SellerBalanceService implements SellerBalances {
    private final LedgerPostingRepository postingRepository;
    private final LedgerTransferRepository transferRepository;
    private final LedgerAccountRepository accountRepository;
    private final Clock clock;

    SellerBalanceService(LedgerPostingRepository postingRepository, LedgerTransferRepository transferRepository, LedgerAccountRepository accountRepository, Clock clock) {
        this.postingRepository = postingRepository;
        this.transferRepository = transferRepository;
        this.accountRepository = accountRepository;
        this.clock = clock;
    }

    @Override
    public void hold(UUID payoutId, BigDecimal requestedPayout, UUID sellerId, Currency currency) {
        if (requestedPayout == null || requestedPayout.signum() <= 0) {
            throw new PayoutNotAllowedException("Requested payout must be positive");
        }
        if (postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_PENDING, payoutId)) {
            throw new PayoutNotAllowedException("Payout is already on hold");
        }

        LedgerAccount sellerAccount = accountRepository.findByTypeAndOwnerIdAndCurrencyForUpdate(LedgerType.SELLER_AVAILABLE, sellerId, currency)
                .orElseThrow(() -> new InsufficientBalanceException("Seller has nothing to withdraw"));

        LedgerAccount payoutPendingAccount = getOrCreateSellerLedgerAccount(LedgerType.SELLER_PAYOUT_PENDING, sellerId, currency);

        BigDecimal accountBalance = transferRepository.balanceOf(sellerAccount);

        if (accountBalance.compareTo(requestedPayout) < 0) {
            throw new InsufficientBalanceException("Requested payout bigger than account balance");
        }

        LedgerPosting ledgerPosting = new LedgerPosting(PostingType.PAYOUT_PENDING, payoutId, clock.instant());

        postingRepository.save(ledgerPosting);

        transferRepository.save(new LedgerTransfer(sellerAccount, payoutPendingAccount, ledgerPosting, requestedPayout));
    }

    @Override
    public void settle(UUID payoutId, BigDecimal amount, UUID sellerId, Currency currency) {
        LedgerAccount existingPayoutPendingAccount = accountRepository.findByTypeAndOwnerIdAndCurrencyForUpdate(
                LedgerType.SELLER_PAYOUT_PENDING, sellerId, currency).orElseThrow(() -> new IllegalStateException("Internal payout error"));

        LedgerPosting holdPosting = postingRepository.findByTypeAndReferenceId(PostingType.PAYOUT_PENDING, payoutId)
                .orElseThrow(() -> new PayoutNotAllowedException("Payout is not on hold"));

        BigDecimal heldAmount = transferRepository.sumByPosting(holdPosting);
        if (amount == null || heldAmount.compareTo(amount) != 0) {
            throw new PayoutNotAllowedException("Payout amount does not match held amount");
        }

        if (postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_COMPLETE, payoutId) ||
                postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_FAILED, payoutId)) {
            throw new PayoutNotAllowedException("Payout already completed/failed");
        }

        LedgerAccount providerAccount = accountRepository.findByTypeAndOwnerIdAndCurrency(LedgerType.PROVIDER, null, currency)
                .orElseThrow(() -> new IllegalStateException("Internal provider payout error"));

        LedgerPosting posting = new LedgerPosting(PostingType.PAYOUT_COMPLETE, payoutId, clock.instant());

        postingRepository.save(posting);

        transferRepository.save(new LedgerTransfer(existingPayoutPendingAccount, providerAccount, posting, amount));
    }

    @Override
    public void release(UUID payoutId, BigDecimal amount, UUID sellerId, Currency currency) {
        LedgerAccount existingPayoutPendingAccount = accountRepository.findByTypeAndOwnerIdAndCurrencyForUpdate(
                LedgerType.SELLER_PAYOUT_PENDING, sellerId, currency).orElseThrow(() -> new IllegalStateException("Internal payout error"));

        LedgerPosting holdPosting = postingRepository.findByTypeAndReferenceId(PostingType.PAYOUT_PENDING, payoutId)
                .orElseThrow(() -> new PayoutNotAllowedException("Payout is not on hold"));

        BigDecimal heldAmount = transferRepository.sumByPosting(holdPosting);
        if (amount == null || heldAmount.compareTo(amount) != 0) {
            throw new PayoutNotAllowedException("Payout amount does not match held amount");
        }

        if (postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_COMPLETE, payoutId) ||
                postingRepository.existsByTypeAndReferenceId(PostingType.PAYOUT_FAILED, payoutId)) {
            throw new PayoutNotAllowedException("Payout already failed/completed");
        }

        LedgerAccount availableSellerAccount = accountRepository.findByTypeAndOwnerIdAndCurrency(LedgerType.SELLER_AVAILABLE, sellerId, currency)
                .orElseThrow(() -> new IllegalStateException("Internal seller payout error"));

        LedgerPosting posting = new LedgerPosting(PostingType.PAYOUT_FAILED, payoutId, clock.instant());

        postingRepository.save(posting);

        transferRepository.save(new LedgerTransfer(existingPayoutPendingAccount, availableSellerAccount, posting, amount));
    }

    //buy with balance
    @Override
    public void debitForOrder(UUID orderId, UUID buyerId, BigDecimal amount, Currency currency) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidPaymentTransitionException("Payment amount must be positive");
        }

        LedgerAccount existingAvailableSellerAccount = accountRepository.findByTypeAndOwnerIdAndCurrencyForUpdate(LedgerType.SELLER_AVAILABLE, buyerId, currency)
                .orElseThrow(() -> new InsufficientBalanceException("Insufficient funds"));

        if (postingRepository.existsByTypeAndReferenceId(PostingType.BALANCE_PAYMENT, orderId)) {
            throw new InvalidPaymentTransitionException("Payment already done");
        }

        BigDecimal accountBalance = transferRepository.balanceOf(existingAvailableSellerAccount);
        if (accountBalance.compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance to pay for order");
        }

        LedgerAccount existingBalanceClearingAccount = accountRepository.findByTypeAndOwnerIdAndCurrency(
                LedgerType.BALANCE_CLEARING, null, currency).orElseThrow(() -> new IllegalStateException("Non-existent balance clearing account"));

        LedgerPosting posting = new LedgerPosting(PostingType.BALANCE_PAYMENT, orderId, clock.instant());

        postingRepository.save(posting);

        transferRepository.save(new LedgerTransfer(existingAvailableSellerAccount, existingBalanceClearingAccount, posting, amount));
    }

    @Transactional(readOnly = true)
    public SellerBalanceResponse getBalances(UUID sellerId, Currency currency) {
        return new SellerBalanceResponse(
                balanceOf(LedgerType.SELLER_PENDING, sellerId, currency),
                balanceOf(LedgerType.SELLER_AVAILABLE, sellerId, currency),
                balanceOf(LedgerType.SELLER_PAYOUT_PENDING, sellerId, currency),
                currency
        );
    }

    private BigDecimal balanceOf(LedgerType type, UUID sellerId, Currency currency) {
        return accountRepository.findByTypeAndOwnerIdAndCurrency(type, sellerId, currency)
                .map(transferRepository::balanceOf)
                .orElse(BigDecimal.ZERO);
    }

    private @NonNull LedgerAccount getOrCreateSellerLedgerAccount(LedgerType ledgerType, UUID sellerId, Currency currency) {
        return accountRepository.findByTypeAndOwnerIdAndCurrency(ledgerType, sellerId, currency)
                .orElseGet(() -> {
                    accountRepository.insertIfMissing(ledgerType.name(), sellerId, currency.name());

                    return accountRepository.findByTypeAndOwnerIdAndCurrency(ledgerType, sellerId, currency).orElseThrow(() -> new SellerNotFoundException("Specified seller still not found after insert"));
                });
    }

}
