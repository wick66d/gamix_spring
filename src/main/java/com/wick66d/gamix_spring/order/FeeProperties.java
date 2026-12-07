package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.store.CategoryType;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@ConfigurationProperties("gamix.fees")
record FeeProperties(Map<CategoryType, FeeRate> commission, FeeRate buyer) {
    FeeProperties {
        if (commission == null) {
            throw new IllegalStateException("No commissions found");
        }
        if (buyer == null) {
            throw new IllegalStateException("No buyer sellerRates found");
        }
        List<CategoryType> missing = new ArrayList<>();
        for (CategoryType categoryType : CategoryType.values()) {
            if (!commission.containsKey(categoryType)) {
                missing.add(categoryType);
            }
        }

        if (!missing.isEmpty()) {
            throw new IllegalStateException("Missing fee sellerRates for : " + missing);
        }

    }
}

record FeeRate(BigDecimal percentageRate, BigDecimal fixedRate) {
    FeeRate {
        if (fixedRate == null || fixedRate.signum() < 0) {
            throw new IllegalStateException("Missing/negative fixed sellerRates");
        }
        if (percentageRate == null || percentageRate.compareTo(BigDecimal.valueOf(1L)) > 0 || percentageRate.compareTo(BigDecimal.valueOf(0L)) < 0) {
            throw new IllegalStateException("Percentage rate limit mismatch");
        }
    }
}