package com.wick66d.gamix_spring.order;

import java.math.BigDecimal;

public record FeeQuote(BigDecimal lineTotal, BigDecimal buyerFee, BigDecimal commission,
                       BigDecimal sellerNet, BigDecimal totalAmount, FeeRate sellerRates, FeeRate buyerRates) {
}
