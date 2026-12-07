package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;

public record SellerBalanceResponse(BigDecimal pending, BigDecimal available, BigDecimal payoutPending,
                                    Currency currency) {
}
