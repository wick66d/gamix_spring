package com.wick66d.gamix_spring.payout;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.util.UUID;

public record PayoutResponse(
        UUID id,
        String provider,
        String providerPayoutId,
        PayoutStatus status,
        BigDecimal amount,
        Currency currency
) {
    public static PayoutResponse from(Payout payout) {
        return new PayoutResponse(payout.getId(), payout.getProvider(), payout.getProviderPayoutId(),
                payout.getStatus(), payout.getAmount(), payout.getCurrency());
    }
}
