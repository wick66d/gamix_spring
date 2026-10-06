package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.store.listing.entities.PriceReviewRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class PriceReviewRuleTest {
    //    Same thresholds Listing uses : 10%, at least 0.10, or 50.00 and more
    private static final PriceReviewRule RULE = new PriceReviewRule(
            new BigDecimal("0.10"),
            new BigDecimal("0.10"),
            new BigDecimal("50.00")

    );

    @ParameterizedTest(name = "{0} -> {1} requires review: {2}")
    @CsvSource({
            "100.00, 109.99, false", //9.99% - just under the threshold
            "100.00, 110.00, true", //10% exactly
            "100.00, 90.00, true", //decreases count too
            "0.50,    0.59, false", //18%, but the change is under the 0.10 minimum
            "0.50,    0.60, true", // 20% and exactly 0.1
            "1000.00, 1049.99, false", //5% and 49.99
            "1000.00, 1050.00, true", //only 5%, but hits the 50.00 cap
            "1000.00, 950.00, true", //same for a decrease

//            no change at all
            "10.00,     10.00, false" //no change at all
    })
    void requiresReview(BigDecimal oldPrice, BigDecimal newPrice,
                        boolean expected) {
        assertEquals(expected, RULE.requiresReview(oldPrice, newPrice));
    }

    @Test
    void usesTheThresholdsItWasCreatedWith() {
        PriceReviewRule strictRule = new PriceReviewRule(
                new BigDecimal("0.01"),
                new BigDecimal("0.01"),
                new BigDecimal("50.00")
        );

//        +2% - fine for the default rule, too much for the strict one
        assertFalse(RULE.requiresReview(
                new BigDecimal("100.00"), new BigDecimal("102.00")));
        assertTrue(strictRule.requiresReview(
                new BigDecimal("100.00"), new BigDecimal("102.00")));
    }

    @Test
    void rejectsNonPositiveOldPrice() {
        // would try to divide the zero when computing percentage
        assertThrows(IllegalArgumentException.class, () -> RULE.requiresReview(BigDecimal.ZERO,
                new BigDecimal("10.00")));
    }
}
