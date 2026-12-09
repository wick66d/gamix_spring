package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.util.UUID;

public interface SellerBalances {
    void hold(UUID payoutId, BigDecimal requestedPayout, UUID sellerId, Currency currency);

    void settle(UUID payoutId, BigDecimal amount, UUID sellerId, Currency currency);

    void release(UUID payoutId, BigDecimal amount, UUID sellerId, Currency currency);

    void debitForOrder(UUID orderId, UUID buyerId, BigDecimal amount, Currency currency);
}
