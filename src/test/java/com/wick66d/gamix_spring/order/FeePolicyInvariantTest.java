package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.CategoryType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

            FeeQuote quote = feePolicy.calculateFeeDetails(quantity, category, lineTotal, Currency.DEFAULT);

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
}