package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.CategoryType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeePolicyInvariantTest {

    @Test
    void feePartsAlwaysAddUpToTotalsForRandomPricesAndQuantities() {
        FeePolicy feePolicy = OrderFixtures.feePolicyImpl;
        CategoryType[] categories = CategoryType.values();
        Random random = new Random(42L);

        for (int i = 0; i < 500; i++) {
            long quantity = 1 + random.nextInt(10);
            BigDecimal unitPrice = BigDecimal.valueOf(3000 + random.nextInt(47000), 2); // 30.00 .. 499.99
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
            CategoryType category = categories[random.nextInt(categories.length)];

            FeeQuote quote = feePolicy.calculateFeeDetails(quantity, category, lineTotal, PaymentMethod.EXTERNAL, Currency.DEFAULT);

            assertEquals(0, quote.lineTotal().compareTo(quote.sellerNet().add(quote.commission())));
            assertEquals(0, quote.totalAmount().compareTo(quote.lineTotal().add(quote.buyerFee())));
            assertEquals(0, quote.totalAmount().compareTo(
                    quote.sellerNet().add(quote.commission()).add(quote.buyerFee())));
            assertEquals(2, quote.sellerNet().scale());
            assertEquals(2, quote.commission().scale());
            assertEquals(2, quote.buyerFee().scale());
            assertEquals(2, quote.totalAmount().scale());
        }
    }

    @Test
    void balancePaymentWaivesBuyerFeeWhileExternalChargesIt() {
        FeePolicy feePolicy = OrderFixtures.feePolicyImpl;
        BigDecimal lineTotal = new BigDecimal("20.00");

        FeeQuote external = feePolicy.calculateFeeDetails(2L, CategoryType.CURRENCY, lineTotal, PaymentMethod.EXTERNAL, Currency.DEFAULT);
        FeeQuote balance = feePolicy.calculateFeeDetails(2L, CategoryType.CURRENCY, lineTotal, PaymentMethod.BALANCE, Currency.DEFAULT);

        assertTrue(external.buyerFee().signum() > 0);
        assertEquals(0, lineTotal.add(external.buyerFee()).compareTo(external.totalAmount()));

        assertEquals(0, BigDecimal.ZERO.compareTo(balance.buyerFee()));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance.buyerRates().percentageRate()));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance.buyerRates().fixedRate()));
        assertEquals(0, lineTotal.compareTo(balance.totalAmount()));
        assertEquals(0, external.commission().compareTo(balance.commission()));
        assertEquals(0, external.sellerNet().compareTo(balance.sellerNet()));
    }
}