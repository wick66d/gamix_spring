package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.CategoryType;

import java.math.BigDecimal;

public interface FeePolicy {
    FeeQuote calculateFeeDetails(Long quantity, CategoryType categoryType, BigDecimal lineTotal, PaymentMethod paymentMethod, Currency currency);
}
