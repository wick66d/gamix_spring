package com.wick66d.gamix_spring.store.listing.entities;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record PriceReviewRule(BigDecimal percentageThreshold,
                              BigDecimal minimumAbsoluteChange,
                              BigDecimal maximumAbsoluteChange) {
    public boolean requiresReview(BigDecimal oldPrice, BigDecimal newPrice){
        if(oldPrice == null || newPrice == null){
            throw new IllegalArgumentException("Both prices are required to evaluate a price change");
        }

        if(oldPrice.signum() <= 0) throw new IllegalArgumentException("Old price must be positive");

        BigDecimal difference = oldPrice.subtract(newPrice).abs();

        if(difference.compareTo(minimumAbsoluteChange) < 0){
            return false;
        }

        BigDecimal percentageChange = difference.divide(oldPrice, 6, RoundingMode.HALF_UP);

        return percentageChange.compareTo(percentageThreshold) >= 0 || difference.compareTo(maximumAbsoluteChange) >= 0;
    }
}
